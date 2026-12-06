"""골드바코드 서버. 실행: python -m uvicorn app.main:app --host 127.0.0.1 --port 8080 (server 폴더에서)"""
import io
import os
import secrets
import time as _time
from collections import defaultdict
from datetime import date, datetime, time, timedelta

import barcode
from barcode.writer import ImageWriter
from fastapi import Depends, FastAPI, HTTPException, Query, Response
from PIL import Image, ImageDraw, ImageFont
from sqlalchemy import delete, func, inspect, or_, select, update
from sqlalchemy.dialects.sqlite import insert as sqlite_insert
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from . import models, schemas
from .db import Base, SessionLocal, engine, get_db
from .security import admin_only, current_user, effective_store, hash_password, new_token, verify_password

SESSION_DAYS = 14

# ---------- 시작 시 점검/초기화 ----------
_insp = inspect(engine)
if _insp.has_table("items") and "stock_qty" in {c["name"] for c in _insp.get_columns("items")}:
    raise RuntimeError("이전 버전 형식의 DB 파일입니다. data 폴더의 DB를 백업 후 지우고 다시 시작하세요.")
Base.metadata.create_all(engine)


def _bootstrap():
    """첫 실행 시 관리자 계정을 만든다. 환경변수 GOLDBARCODE_ADMIN_PASSWORD 가 있으면 그 비밀번호로(재)설정."""
    env_pw = os.environ.get("GOLDBARCODE_ADMIN_PASSWORD", "")
    with SessionLocal() as db:
        admin = db.scalar(select(models.User).where(models.User.username == "admin"))
        if admin is None and db.scalar(select(func.count(models.User.id))) == 0:
            pw = env_pw or secrets.token_urlsafe(9)
            db.add(models.User(username="admin", display_name="관리자", role="admin",
                               pw_hash=hash_password(pw)))
            db.commit()
            print("=" * 60)
            print(" 관리자 계정이 생성되었습니다.  아이디: admin")
            print(f" 임시 비밀번호: {pw}")
            print(" 로그인 후 반드시 비밀번호를 변경하세요. (이 메시지는 다시 표시되지 않습니다)")
            print("=" * 60)
        elif admin is not None and env_pw:
            admin.pw_hash = hash_password(env_pw)
            admin.active = True
            db.execute(delete(models.Session).where(models.Session.user_id == admin.id))
            db.commit()
            print("관리자(admin) 비밀번호가 환경변수 값으로 재설정되었습니다.")


_bootstrap()

app = FastAPI(title="GoldBarcode", docs_url=None, redoc_url=None, openapi_url=None)


@app.get("/api/health")
def health():
    return {"ok": True}


def _commit(db: Session, msg: str):
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(409, msg)


def _user_out(u: models.User) -> schemas.UserOut:
    return schemas.UserOut(id=u.id, username=u.username, display_name=u.display_name, role=u.role,
                           store_id=u.store_id, store_name=u.store.name if u.store else None, active=u.active)


# ---------- 인증 ----------
_fails: dict[str, list[float]] = defaultdict(list)


@app.post("/api/auth/login", response_model=schemas.LoginOut)
def login(body: schemas.LoginIn, db: Session = Depends(get_db)):
    key = body.username.strip().lower()
    now = _time.time()
    _fails[key] = [t for t in _fails[key] if now - t < 300]
    if len(_fails[key]) >= 5:
        raise HTTPException(429, "로그인 시도가 너무 많습니다. 5분 뒤에 다시 시도해 주세요")
    user = db.scalar(select(models.User).where(func.lower(models.User.username) == key))
    ok = verify_password(body.password, user.pw_hash) if user else verify_password(body.password, "x$00$00")
    if not (user and ok and user.active):
        _fails[key].append(now)
        raise HTTPException(401, "아이디 또는 비밀번호가 올바르지 않습니다")
    _fails.pop(key, None)
    db.execute(delete(models.Session).where(models.Session.expires_at < datetime.now()))
    token, th = new_token()
    db.add(models.Session(token_hash=th, user_id=user.id,
                          expires_at=datetime.now() + timedelta(days=SESSION_DAYS)))
    db.commit()
    return schemas.LoginOut(token=token, user=_user_out(user))


@app.get("/api/auth/me", response_model=schemas.UserOut)
def me(user: models.User = Depends(current_user)):
    return _user_out(user)


@app.post("/api/auth/logout", status_code=204)
def logout(user: models.User = Depends(current_user), db: Session = Depends(get_db)):
    # 현재 사용자의 모든 세션을 종료한다
    db.execute(delete(models.Session).where(models.Session.user_id == user.id))
    db.commit()
    return Response(status_code=204)


@app.post("/api/auth/password", status_code=204)
def change_password(body: schemas.PasswordChange, user: models.User = Depends(current_user),
                    db: Session = Depends(get_db)):
    if not verify_password(body.old_password, user.pw_hash):
        raise HTTPException(400, "현재 비밀번호가 올바르지 않습니다")
    user.pw_hash = hash_password(body.new_password)
    db.commit()
    return Response(status_code=204)


# ---------- 매장 / 직원 (관리자) ----------
@app.get("/api/stores", response_model=list[schemas.StoreOut])
def list_stores(user: models.User = Depends(current_user), db: Session = Depends(get_db)):
    stmt = select(models.Store).order_by(models.Store.name)
    if user.role != "admin":
        stmt = stmt.where(models.Store.id == user.store_id)
    return db.scalars(stmt).all()


@app.post("/api/stores", response_model=schemas.StoreOut, status_code=201)
def create_store(body: schemas.StoreIn, _: models.User = Depends(admin_only), db: Session = Depends(get_db)):
    s = models.Store(name=body.name, active=body.active)
    db.add(s)
    _commit(db, "이미 있는 매장 이름입니다")
    return s


@app.put("/api/stores/{store_id}", response_model=schemas.StoreOut)
def update_store(store_id: int, body: schemas.StoreIn, _: models.User = Depends(admin_only),
                 db: Session = Depends(get_db)):
    s = db.get(models.Store, store_id)
    if not s:
        raise HTTPException(404, "매장이 없습니다")
    s.name, s.active = body.name, body.active
    _commit(db, "이미 있는 매장 이름입니다")
    return s


@app.get("/api/users", response_model=list[schemas.UserOut])
def list_users(_: models.User = Depends(admin_only), db: Session = Depends(get_db)):
    return [_user_out(u) for u in db.scalars(select(models.User).order_by(models.User.username))]


def _check_staff_store(role: str, store_id: int | None, db: Session):
    if store_id is not None and db.get(models.Store, store_id) is None:
        raise HTTPException(400, "존재하지 않는 매장입니다")
    if role == "staff" and store_id is None:
        raise HTTPException(400, "직원 계정은 소속 매장이 필요합니다")


@app.post("/api/users", response_model=schemas.UserOut, status_code=201)
def create_user(body: schemas.UserCreate, _: models.User = Depends(admin_only), db: Session = Depends(get_db)):
    _check_staff_store(body.role, body.store_id, db)
    u = models.User(username=body.username, display_name=body.display_name.strip(), role=body.role,
                    store_id=body.store_id, pw_hash=hash_password(body.password))
    db.add(u)
    _commit(db, "이미 사용 중인 아이디입니다")
    return _user_out(u)


@app.put("/api/users/{user_id}", response_model=schemas.UserOut)
def update_user(user_id: int, body: schemas.UserUpdate, admin: models.User = Depends(admin_only),
                db: Session = Depends(get_db)):
    u = db.get(models.User, user_id)
    if not u:
        raise HTTPException(404, "직원이 없습니다")
    if u.id == admin.id and (body.active is False or (body.role and body.role != "admin")):
        raise HTTPException(400, "자기 자신의 권한/활성 상태는 바꿀 수 없습니다")
    if body.display_name is not None:
        u.display_name = body.display_name.strip()
    if body.role:
        u.role = body.role
    if body.clear_store:
        u.store_id = None
    elif body.store_id is not None:
        u.store_id = body.store_id
    _check_staff_store(u.role, u.store_id, db)
    kill_sessions = False
    if body.password:
        u.pw_hash = hash_password(body.password)
        kill_sessions = True
    if body.active is not None:
        u.active = body.active
        kill_sessions = kill_sessions or not body.active
    if kill_sessions or body.role or body.store_id is not None or body.clear_store:
        db.execute(delete(models.Session).where(models.Session.user_id == u.id))
    db.commit()
    return _user_out(u)


# ---------- 물품 ----------
def _stock_subq(store_id: int | None):
    q = select(models.Stock.item_id, func.sum(models.Stock.qty).label("qty")).group_by(models.Stock.item_id)
    if store_id is not None:
        q = q.where(models.Stock.store_id == store_id)
    return q.subquery()


def _item_out(item: models.Item, qty: int) -> schemas.ItemOut:
    return schemas.ItemOut(id=item.id, name=item.name, price=item.price, weight_g=item.weight_g,
                           karat=item.karat, barcode=item.barcode, notes=item.notes, stock_qty=int(qty or 0),
                           created_at=item.created_at, updated_at=item.updated_at)


def _items(db: Session, store_id: int | None, *where, limit: int = 500):
    sq = _stock_subq(store_id)
    stmt = (select(models.Item, func.coalesce(sq.c.qty, 0))
            .outerjoin(sq, sq.c.item_id == models.Item.id).where(*where)
            .order_by(models.Item.name).limit(limit))
    return [_item_out(i, q) for i, q in db.execute(stmt)]


def _one_item(db: Session, store_id: int | None, *where) -> schemas.ItemOut | None:
    r = _items(db, store_id, *where, limit=1)
    return r[0] if r else None


@app.get("/api/items", response_model=list[schemas.ItemOut])
def search_items(q: str = "", store_id: int | None = None, limit: int = Query(500, le=2000),
                 user: models.User = Depends(current_user), db: Session = Depends(get_db)):
    sid = effective_store(user, store_id)
    where = []
    if q.strip():
        like = f"%{q.strip()}%"
        where.append(or_(models.Item.name.like(like), models.Item.barcode.like(like)))
    return _items(db, sid, *where, limit=limit)


@app.get("/api/items/barcode/{code}", response_model=schemas.ItemOut)
def item_by_barcode(code: str, store_id: int | None = None, user: models.User = Depends(current_user),
                    db: Session = Depends(get_db)):
    r = _one_item(db, effective_store(user, store_id), models.Item.barcode == code.strip())
    if not r:
        raise HTTPException(404, "등록되지 않은 바코드입니다")
    return r


@app.get("/api/items/{item_id}", response_model=schemas.ItemOut)
def get_item(item_id: int, store_id: int | None = None, user: models.User = Depends(current_user),
             db: Session = Depends(get_db)):
    r = _one_item(db, effective_store(user, store_id), models.Item.id == item_id)
    if not r:
        raise HTTPException(404, "물품이 없습니다")
    return r


def _add_stock_row(db: Session, item_id: int, store_id: int):
    db.execute(sqlite_insert(models.Stock).values(item_id=item_id, store_id=store_id, qty=0)
               .on_conflict_do_nothing())


@app.post("/api/items", response_model=schemas.ItemOut, status_code=201)
def create_item(body: schemas.ItemIn, store_id: int | None = None, user: models.User = Depends(admin_only),
                db: Session = Depends(get_db)):
    sid = effective_store(user, store_id)
    data = body.model_dump(exclude={"stock_qty"})
    item = models.Item(**data)
    db.add(item)
    try:
        db.flush()
    except IntegrityError:
        db.rollback()
        raise HTTPException(409, "이미 사용 중인 바코드입니다")
    if sid is not None and body.stock_qty:
        _add_stock_row(db, item.id, sid)
        db.execute(update(models.Stock).where(models.Stock.item_id == item.id, models.Stock.store_id == sid)
                   .values(qty=body.stock_qty))
    db.commit()
    return _one_item(db, sid, models.Item.id == item.id)


@app.put("/api/items/{item_id}", response_model=schemas.ItemOut)
def update_item(item_id: int, body: schemas.ItemIn, store_id: int | None = None,
                user: models.User = Depends(admin_only), db: Session = Depends(get_db)):
    item = db.get(models.Item, item_id)
    if not item:
        raise HTTPException(404, "물품이 없습니다")
    for k, v in body.model_dump(exclude={"stock_qty"}).items():
        setattr(item, k, v)
    _commit(db, "이미 사용 중인 바코드입니다")
    return _one_item(db, effective_store(user, store_id), models.Item.id == item_id)


@app.post("/api/items/{item_id}/stock", response_model=schemas.ItemOut)
def adjust_stock(item_id: int, delta: int, store_id: int | None = None,
                 user: models.User = Depends(current_user), db: Session = Depends(get_db)):
    sid = effective_store(user, store_id)
    if sid is None:
        raise HTTPException(400, "매장을 선택해 주세요")
    if db.get(models.Item, item_id) is None:
        raise HTTPException(404, "물품이 없습니다")
    _add_stock_row(db, item_id, sid)
    res = db.execute(update(models.Stock)
                     .where(models.Stock.item_id == item_id, models.Stock.store_id == sid,
                            models.Stock.qty + delta >= 0)
                     .values(qty=models.Stock.qty + delta))
    if res.rowcount == 0:
        db.rollback()
        raise HTTPException(400, "재고는 음수가 될 수 없습니다")
    db.execute(update(models.Item).where(models.Item.id == item_id).values(updated_at=datetime.now()))
    db.commit()
    return _one_item(db, sid, models.Item.id == item_id)


@app.delete("/api/items/{item_id}", status_code=204)
def delete_item(item_id: int, _: models.User = Depends(admin_only), db: Session = Depends(get_db)):
    item = db.get(models.Item, item_id)
    if not item:
        raise HTTPException(404, "물품이 없습니다")
    db.delete(item)  # 판매 이력은 스냅샷이라 유지되고, 재고 행은 함께 삭제된다
    db.commit()
    return Response(status_code=204)


# ---------- 판매 ----------
def _sale_out(s: models.Sale) -> schemas.SaleOut:
    return schemas.SaleOut(id=s.id, store_id=s.store_id, store_name=s.store.name,
                           seller=(s.user.display_name or s.user.username) if s.user else "",
                           sold_at=s.sold_at, total=s.total, notes=s.notes, lines=s.lines)


@app.post("/api/sales", response_model=schemas.SaleOut, status_code=201)
def create_sale(body: schemas.SaleIn, store_id: int | None = None, user: models.User = Depends(current_user),
                db: Session = Depends(get_db)):
    sid = effective_store(user, store_id)
    if sid is None:
        raise HTTPException(400, "매장을 선택해 주세요")
    sale = models.Sale(store_id=sid, user_id=user.id, total=0, notes=body.notes.strip())
    total = 0
    for ln in body.lines:
        item = db.get(models.Item, ln.item_id)
        if not item:
            db.rollback()
            raise HTTPException(404, f"물품이 없습니다: id={ln.item_id}")
        # 조건부 UPDATE 로 동시 판매에도 재고가 음수가 되지 않게 한다
        res = db.execute(update(models.Stock)
                         .where(models.Stock.item_id == item.id, models.Stock.store_id == sid,
                                models.Stock.qty >= ln.qty)
                         .values(qty=models.Stock.qty - ln.qty))
        if res.rowcount == 0:
            db.rollback()
            raise HTTPException(409, f"재고 부족: {item.name}")
        price = item.price if ln.unit_price is None else ln.unit_price
        total += price * ln.qty
        sale.lines.append(models.SaleLine(item_id=item.id, item_name=item.name, barcode=item.barcode,
                                          qty=ln.qty, unit_price=price))
    sale.total = total
    db.add(sale)
    db.commit()
    return _sale_out(sale)


@app.get("/api/sales", response_model=list[schemas.SaleSummary])
def list_sales(from_: date | None = Query(None, alias="from"), to: date | None = None,
               store_id: int | None = None, user: models.User = Depends(current_user),
               db: Session = Depends(get_db)):
    stmt = select(models.Sale).order_by(models.Sale.sold_at.desc()).limit(1000)
    # 직원은 자기 매장만, 관리자는 store_id 가 없으면 전체
    sid = user.store_id if user.role != "admin" else store_id
    if sid is not None:
        stmt = stmt.where(models.Sale.store_id == sid)
    if from_:
        stmt = stmt.where(models.Sale.sold_at >= datetime.combine(from_, time.min))
    if to:
        stmt = stmt.where(models.Sale.sold_at < datetime.combine(to + timedelta(days=1), time.min))
    return [schemas.SaleSummary(id=s.id, store_id=s.store_id, store_name=s.store.name, sold_at=s.sold_at,
                                total=s.total, line_count=len(s.lines),
                                first_item=s.lines[0].item_name if s.lines else "")
            for s in db.scalars(stmt).unique()]


@app.get("/api/sales/{sale_id}", response_model=schemas.SaleOut)
def get_sale(sale_id: int, user: models.User = Depends(current_user), db: Session = Depends(get_db)):
    sale = db.get(models.Sale, sale_id)
    if not sale or (user.role != "admin" and sale.store_id != user.store_id):
        raise HTTPException(404, "판매 내역이 없습니다")
    return _sale_out(sale)


@app.get("/api/stats/today")
def today_stats(store_id: int | None = None, user: models.User = Depends(current_user),
                db: Session = Depends(get_db)):
    sid = effective_store(user, store_id)
    stmt = select(func.count(models.Sale.id), func.coalesce(func.sum(models.Sale.total), 0)).where(
        models.Sale.sold_at >= datetime.combine(date.today(), time.min))
    if sid is not None:
        stmt = stmt.where(models.Sale.store_id == sid)
    cnt, total = db.execute(stmt).one()
    return {"count": cnt, "total": total}


# ---------- 바코드 이미지 ----------
@app.get("/api/barcodes/code128")
def code128(text: str = Query(min_length=1, max_length=64), height: int = Query(120, ge=40, le=600),
            _: models.User = Depends(current_user)):
    try:
        code = barcode.get("code128", text, writer=ImageWriter())
        buf = io.BytesIO()
        code.write(buf, options={"write_text": False, "module_height": height / 10,
                                 "module_width": 0.4, "quiet_zone": 4, "dpi": 300})
    except Exception:
        raise HTTPException(400, "바코드를 만들 수 없는 문자열입니다")
    bars = Image.open(buf).convert("RGB")
    font = ImageFont.load_default(size=28)
    d = ImageDraw.Draw(bars)
    tw = d.textlength(text, font=font)
    w = max(bars.width, int(tw) + 16)
    out = Image.new("RGB", (w, bars.height + 44), "white")
    out.paste(bars, ((w - bars.width) // 2, 0))
    ImageDraw.Draw(out).text(((w - tw) / 2, bars.height + 4), text, fill="black", font=font)
    png = io.BytesIO()
    out.save(png, "PNG")
    return Response(png.getvalue(), media_type="image/png")
