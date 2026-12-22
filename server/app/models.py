"""SQLAlchemy models – 5 bảng theo Phụ lục A. Owner: Tú.

Mọi id là UUID dạng chuỗi 36 ký tự. Riêng assignments.id do APP tạo (để upsert offline).
Thời gian lưu theo UTC (kiểu UTCDateTime bên dưới).

Hai loại thời gian ở bảng assignments / assignment_status:
- updated_at: giờ SỬA trên điện thoại (app gửi lên) -> dùng để so "bản mới hơn thắng".
- server_updated_at: giờ SERVER nhận bản ghi -> dùng cho GET ?since. Không dùng giờ điện thoại
  ở đây được: bài sửa offline lúc 10:00 nhưng 12:00 mới đẩy lên sẽ bị máy khác (đã đồng bộ tới 11:00) bỏ sót.
"""
import uuid
from datetime import datetime, timezone

from sqlalchemy import Boolean, DateTime, ForeignKey, String, Text
from sqlalchemy.dialects import mysql
from sqlalchemy.orm import Mapped, mapped_column
from sqlalchemy.types import TypeDecorator

from .database import Base


def _uuid() -> str:
    return str(uuid.uuid4())


def utc_now() -> datetime:
    return datetime.now(timezone.utc)


class UTCDateTime(TypeDecorator):
    """Cột thời gian luôn là UTC.

    MySQL DATETIME và SQLite không lưu múi giờ, đọc ra sẽ là datetime "naive" -> JSON thiếu "Z"
    và app (Instant.parse) không đọc được. Kiểu này: ghi vào DB dạng naive UTC, đọc ra gắn lại UTC.
    Trên MySQL dùng DATETIME(6) để giữ phần micro giây (so sánh updated_at "mới hơn thắng").
    """

    impl = DateTime
    cache_ok = True

    def load_dialect_impl(self, dialect):
        if dialect.name == "mysql":
            return dialect.type_descriptor(mysql.DATETIME(fsp=6))
        return dialect.type_descriptor(DateTime())

    def process_bind_param(self, value: datetime | None, dialect):
        if value is None:
            return None
        if value.tzinfo is None:  # không có múi giờ -> coi như UTC
            return value
        return value.astimezone(timezone.utc).replace(tzinfo=None)

    def process_result_value(self, value: datetime | None, dialect):
        return None if value is None else value.replace(tzinfo=timezone.utc)


class User(Base):
    __tablename__ = "users"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uuid)
    email: Mapped[str] = mapped_column(String(255), unique=True, index=True)
    password_hash: Mapped[str] = mapped_column(String(255))
    display_name: Mapped[str] = mapped_column(String(100))
    created_at: Mapped[datetime] = mapped_column(UTCDateTime(), default=utc_now)


class Course(Base):
    __tablename__ = "courses"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uuid)
    name: Mapped[str] = mapped_column(String(100))
    code: Mapped[str] = mapped_column(String(20))
    join_code: Mapped[str] = mapped_column(String(6), unique=True, index=True)
    owner_id: Mapped[str] = mapped_column(ForeignKey("users.id"))
    created_at: Mapped[datetime] = mapped_column(UTCDateTime(), default=utc_now)


class CourseMember(Base):
    __tablename__ = "course_members"

    course_id: Mapped[str] = mapped_column(ForeignKey("courses.id"), primary_key=True)
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id"), primary_key=True)
    role: Mapped[str] = mapped_column(String(10), default="MEMBER")  # OWNER | MEMBER
    joined_at: Mapped[datetime] = mapped_column(UTCDateTime(), default=utc_now)


class Assignment(Base):
    __tablename__ = "assignments"

    id: Mapped[str] = mapped_column(String(36), primary_key=True)  # UUID do app tạo
    title: Mapped[str] = mapped_column(String(100))
    note: Mapped[str] = mapped_column(Text, default="")
    due_at: Mapped[datetime] = mapped_column(UTCDateTime())
    course_id: Mapped[str | None] = mapped_column(ForeignKey("courses.id"), nullable=True)
    owner_id: Mapped[str] = mapped_column(ForeignKey("users.id"))
    updated_at: Mapped[datetime] = mapped_column(UTCDateTime(), default=utc_now)
    server_updated_at: Mapped[datetime] = mapped_column(UTCDateTime(), default=utc_now, index=True)
    deleted: Mapped[bool] = mapped_column(Boolean, default=False)


class AssignmentStatus(Base):
    """Trạng thái hoàn thành RIÊNG của từng người với từng bài (khoá chính kép)."""

    __tablename__ = "assignment_status"

    assignment_id: Mapped[str] = mapped_column(ForeignKey("assignments.id"), primary_key=True)
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id"), primary_key=True)
    completed: Mapped[bool] = mapped_column(Boolean, default=False)
    updated_at: Mapped[datetime] = mapped_column(UTCDateTime(), default=utc_now)
    server_updated_at: Mapped[datetime] = mapped_column(UTCDateTime(), default=utc_now, index=True)
