"""Hash mật khẩu, tạo/đọc JWT và dependency get_current_user. Owner: Tú – tuần 2.

Gợi ý: passlib CryptContext(schemes=["bcrypt"]), python-jose jwt.encode/decode,
secret = os.environ["JWT_SECRET"], hạn 7 ngày. Token sai/hết hạn -> 401.
"""
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from .database import get_db
from .models import User

bearer_scheme = HTTPBearer(auto_error=False)


def hash_password(password: str) -> str:
    raise NotImplementedError("Tú – tuần 2")


def verify_password(password: str, password_hash: str) -> bool:
    raise NotImplementedError("Tú – tuần 2")


def create_access_token(user_id: str) -> str:
    raise NotImplementedError("Tú – tuần 2")


def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User:
    """Đọc header Authorization: Bearer <token>, trả về User hoặc 401."""
    # TODO(Tú – tuần 2): decode token, lấy user từ db, sai/hết hạn -> 401.
    raise HTTPException(status.HTTP_401_UNAUTHORIZED, detail="Not authenticated")
