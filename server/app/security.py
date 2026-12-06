"""비밀번호 해시, 세션 토큰, 인증 의존성."""
import hashlib
import hmac
import os
import secrets
from datetime import datetime

from fastapi import Depends, Header, HTTPException
from sqlalchemy import select
from sqlalchemy.orm import Session as DbSession

from . import models
from .db import get_db

_N, _R, _P = 2 ** 14, 8, 1


def hash_password(pw: str) -> str:
    salt = os.urandom(16)
    h = hashlib.scrypt(pw.encode(), salt=salt, n=_N, r=_R, p=_P, dklen=32)
    return f"scrypt${salt.hex()}${h.hex()}"


def verify_password(pw: str, stored: str) -> bool:
    try:
        _, salt, h = stored.split("$")
        calc = hashlib.scrypt(pw.encode(), salt=bytes.fromhex(salt), n=_N, r=_R, p=_P, dklen=32)
        return hmac.compare_digest(calc, bytes.fromhex(h))
    except Exception:
        return False


def hash_token(token: str) -> str:
    return hashlib.sha256(token.encode()).hexdigest()


def new_token() -> tuple[str, str]:
    t = secrets.token_urlsafe(32)
    return t, hash_token(t)


def current_user(authorization: str = Header(default=""), db: DbSession = Depends(get_db)) -> models.User:
    scheme, _, token = authorization.partition(" ")
    if scheme.lower() != "bearer" or not token:
        raise HTTPException(401, "로그인이 필요합니다")
    sess = db.scalar(select(models.Session).where(
        models.Session.token_hash == hash_token(token), models.Session.expires_at > datetime.now()))
    user = db.get(models.User, sess.user_id) if sess else None
    if not user or not user.active:
        raise HTTPException(401, "로그인이 필요합니다")
    return user


def admin_only(user: models.User = Depends(current_user)) -> models.User:
    if user.role != "admin":
        raise HTTPException(403, "관리자 권한이 필요합니다")
    return user


def effective_store(user: models.User, store_id: int | None) -> int | None:
    """직원은 항상 자기 매장. 관리자는 지정한 매장(없으면 소속 매장, 그것도 없으면 None)."""
    if user.role != "admin":
        return user.store_id
    return store_id if store_id is not None else user.store_id
