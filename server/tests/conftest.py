import os

# Mỗi test XOÁ SẠCH bảng (fresh_db) nên KHÔNG BAO GIỜ được chạy trên DB thật.
# Ghi đè (không dùng setdefault) để DATABASE_URL có sẵn trong terminal/.env cũng không lọt vào.
# Muốn thử trên MySQL: tạo DB riêng rồi đặt TEST_DATABASE_URL. Phải đặt TRƯỚC khi import app.
os.environ["DATABASE_URL"] = os.getenv("TEST_DATABASE_URL", "sqlite:///./test_duesoon.db")
os.environ["JWT_SECRET"] = "test-secret"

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


@pytest.fixture
def make_user(client):
    """Đăng ký một tài khoản, trả về header Authorization để gọi các API cần đăng nhập."""

    def _make(email: str = "tu@example.com", password: str = "secret123", name: str = "Tú"):
        response = client.post(
            "/auth/register",
            json={"email": email, "password": password, "display_name": name},
        )
        assert response.status_code == 201, response.text
        return {"Authorization": f"Bearer {response.json()['access_token']}"}

    return _make
