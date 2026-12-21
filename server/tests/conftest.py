import os

# Test dùng SQLite trong file tạm, không đụng MySQL thật. Phải đặt TRƯỚC khi import app.
os.environ.setdefault("DATABASE_URL", "sqlite:///./test_duesoon.db")
os.environ.setdefault("JWT_SECRET", "test-secret")

import pytest  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402

from app.database import Base, engine  # noqa: E402
from app.main import app  # noqa: E402


@pytest.fixture(autouse=True)
def fresh_db():
    """Mỗi test bắt đầu với DB trống, để chạy lại nhiều lần không bị 409 do dữ liệu cũ."""
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield


@pytest.fixture
def client():
    with TestClient(app) as c:
        yield c
