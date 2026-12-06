"""SQLite 연결 설정. DB 경로는 환경변수 GOLDBARCODE_DB 로 바꿀 수 있다."""
import os
import sys
from pathlib import Path

from sqlalchemy import create_engine, event
from sqlalchemy.orm import DeclarativeBase, sessionmaker

# exe 로 묶였을 때는 exe 옆 data 폴더, 개발 시에는 프로젝트 data 폴더
_BASE = Path(sys.executable).parent if getattr(sys, "frozen", False) else Path(__file__).resolve().parents[2]
DEFAULT_DB = _BASE / "data" / "goldbarcode.db"
DB_PATH = Path(os.environ.get("GOLDBARCODE_DB", DEFAULT_DB))
DB_PATH.parent.mkdir(parents=True, exist_ok=True)

engine = create_engine(
    f"sqlite:///{DB_PATH}",
    connect_args={"check_same_thread": False, "timeout": 15},
)


@event.listens_for(engine, "connect")
def _pragmas(dbapi_conn, _):
    cur = dbapi_conn.cursor()
    cur.execute("PRAGMA journal_mode=WAL")  # 여러 PC 동시 접속 대비
    cur.execute("PRAGMA foreign_keys=ON")
    cur.close()


SessionLocal = sessionmaker(bind=engine, autoflush=False, expire_on_commit=False)


class Base(DeclarativeBase):
    pass


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
