"""Hash mật khẩu, tạo/đọc JWT và dependency get_current_user. Owner: Tú.

- Mật khẩu: bcrypt (có salt ngẫu nhiên, chậm có chủ đích để khó dò). bcrypt chỉ nhận tối đa 72 byte.
- Token: JWT ký HS256 bằng JWT_SECRET (biến môi trường), `sub` = user id, hết hạn sau JWT_EXPIRE_DAYS ngày.
- Token thiếu / sai chữ ký / hết hạn / user không còn -> 401.
"""
import os
from datetime import datetime, timedelta, timezone

import bcrypt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from jose import JWTError, jwt
from sqlalchemy.orm import Session

from .database import get_db
from .models import User

ALGORITHM = "HS256"
MAX_PASSWORD_BYTES = 72  # giới hạn của bcrypt

bearer_scheme = HTTPBearer(auto_error=False)


def jwt_secret() -> str:
    """Đọc JWT_SECRET. Thiếu thì dừng hẳn (main.py gọi lúc khởi động) thay vì ký token bằng chuỗi rỗng."""
    secret = os.getenv("JWT_SECRET")
    if not secret:
        raise RuntimeError("Chưa đặt biến môi trường JWT_SECRET (xem server/.env.example)")
    return secret


def hash_password(password: str) -> str:
    return bcrypt.hashpw(password.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")


def verify_password(password: str, password_hash: str) -> bool:
    try:
        return bcrypt.checkpw(password.encode("utf-8"), password_hash.encode("utf-8"))
    except ValueError:  # mật khẩu > 72 byte hoặc hash hỏng -> coi như sai
        return False


def create_access_token(user_id: str) -> str:
    now = datetime.now(timezone.utc)
    expire_days = int(os.getenv("JWT_EXPIRE_DAYS", "7"))
    payload = {"sub": user_id, "iat": now, "exp": now + timedelta(days=expire_days)}
    return jwt.encode(payload, jwt_secret(), algorithm=ALGORITHM)


def _unauthorized(detail: str) -> HTTPException:
    return HTTPException(
        status.HTTP_401_UNAUTHORIZED,
        detail=detail,
        headers={"WWW-Authenticate": "Bearer"},
    )


def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User:
    """Đọc header Authorization: Bearer <token>, trả về User hoặc 401."""
    if credentials is None:
        raise _unauthorized("Not authenticated")
    try:
        # jwt.decode tự kiểm tra chữ ký và hạn (exp); chỉ chấp nhận đúng thuật toán HS256.
        payload = jwt.decode(credentials.credentials, jwt_secret(), algorithms=[ALGORITHM])
    except JWTError:
        raise _unauthorized("Token không hợp lệ hoặc đã hết hạn")

    user_id = payload.get("sub")
    user = db.get(User, user_id) if isinstance(user_id, str) else None
    if user is None:
        raise _unauthorized("Tài khoản không tồn tại")
    return user
