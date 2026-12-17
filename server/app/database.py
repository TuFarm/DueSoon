"""Kết nối cơ sở dữ liệu. Owner: Tú.

DATABASE_URL đọc từ biến môi trường (file .env khi chạy local).
Nếu không đặt, dùng SQLite để test nhanh – production luôn là MySQL.
"""
import os
from collections.abc import Generator

from dotenv import load_dotenv
from sqlalchemy import create_engine
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker

load_dotenv()

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./duesoon_dev.db")

_connect_args = {"check_same_thread": False} if DATABASE_URL.startswith("sqlite") else {}
engine = create_engine(DATABASE_URL, pool_pre_ping=True, connect_args=_connect_args)
SessionLocal = sessionmaker(bind=engine, autoflush=False, expire_on_commit=False)


class Base(DeclarativeBase):
    pass


def get_db() -> Generator[Session, None, None]:
    """Dependency FastAPI: mỗi request một session, tự đóng khi xong."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
