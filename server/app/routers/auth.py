"""POST /auth/register, POST /auth/login, GET /me. Owner: Tú – tuần 2.

Mã lỗi: 400 dữ liệu sai, 401 sai mật khẩu, 409 email đã tồn tại.
"""
from fastapi import APIRouter, Depends, HTTPException, status

from ..models import User
from ..schemas import LoginRequest, RegisterRequest, TokenResponse, UserOut
from ..security import get_current_user

router = APIRouter(tags=["auth"])


def _todo() -> HTTPException:
    return HTTPException(status.HTTP_501_NOT_IMPLEMENTED, detail="TODO (Tú – tuần 2)")


@router.post("/auth/register", response_model=TokenResponse, status_code=201)
def register(body: RegisterRequest) -> TokenResponse:
    raise _todo()


@router.post("/auth/login", response_model=TokenResponse)
def login(body: LoginRequest) -> TokenResponse:
    raise _todo()


@router.get("/me", response_model=UserOut)
def me(user: User = Depends(get_current_user)) -> UserOut:
    return UserOut(id=user.id, email=user.email, display_name=user.display_name)
