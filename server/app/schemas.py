"""Pydantic schemas = hình dạng JSON của API. PHẢI khớp với docs/API.md và DTO bên app
(app/src/main/java/com/duesoon/data/remote/dto). Owner: Tú.
"""
from datetime import datetime, timezone
from typing import Annotated

from pydantic import AfterValidator, BaseModel, EmailStr, Field, field_validator


def _to_utc(value: datetime) -> datetime:
    """Chuẩn hoá về UTC có múi giờ. Chuỗi thiếu múi giờ được coi là UTC."""
    if value.tzinfo is None:
        return value.replace(tzinfo=timezone.utc)
    return value.astimezone(timezone.utc)


# Dùng cho MỌI trường thời gian: so sánh an toàn và JSON luôn ra dạng "...Z".
UtcDatetime = Annotated[datetime, AfterValidator(_to_utc)]


# ---------- Auth ----------
class RegisterRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=6)
    display_name: str = Field(min_length=1, max_length=100)

    @field_validator("password")
    @classmethod
    def _password_fits_bcrypt(cls, value: str) -> str:
        # bcrypt chỉ nhận tối đa 72 byte (chữ có dấu chiếm 2–3 byte) -> báo 422 thay vì lỗi 500.
        if len(value.encode("utf-8")) > 72:
            raise ValueError("Mật khẩu quá dài (tối đa 72 byte)")
        return value

    @field_validator("display_name")
    @classmethod
    def _display_name_not_blank(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("Tên hiển thị không được để trống")
        return value


class LoginRequest(BaseModel):
    email: EmailStr
    password: str


class TokenResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"


class UserOut(BaseModel):
    id: str
    email: EmailStr
    display_name: str


# ---------- Assignments ----------
class AssignmentUpsert(BaseModel):
    title: str = Field(min_length=1, max_length=100)
    note: str = ""
    due_at: UtcDatetime
    course_id: str | None = None
    updated_at: UtcDatetime


class AssignmentOut(BaseModel):
    id: str
    title: str
    note: str
    due_at: UtcDatetime
    course_id: str | None
    owner_id: str
    completed: bool  # trạng thái của NGƯỜI DÙNG HIỆN TẠI (từ assignment_status)
    updated_at: UtcDatetime
    deleted: bool


class StatusUpdate(BaseModel):
    completed: bool
    updated_at: UtcDatetime


# ---------- Courses ----------
class CourseCreate(BaseModel):
    name: str = Field(min_length=1, max_length=100)
    code: str = Field(min_length=1, max_length=20)

    @field_validator("name", "code")
    @classmethod
    def _not_blank(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("Không được để trống")
        return value.strip()


class JoinCourseRequest(BaseModel):
    join_code: str = Field(min_length=6, max_length=6)


class CourseOut(BaseModel):
    id: str
    name: str
    code: str
    join_code: str
    is_owner: bool


class MemberOut(BaseModel):
    user_id: str
    display_name: str
    email: EmailStr
    role: str
    completed_count: int
    total_count: int
