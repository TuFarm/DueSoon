from fastapi.testclient import TestClient

from app.main import app


def test_health():
    with TestClient(app) as client:
        response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"status": "ok"}


def test_protected_endpoint_requires_token():
    with TestClient(app) as client:
        response = client.get("/me")
    assert response.status_code == 401


# TODO(Tú – tuần 5): tests/test_auth.py, tests/test_courses.py
# - đăng nhập sai mật khẩu -> 401
# - tham gia lớp bằng mã sai -> 404, tham gia lần hai -> 409
# - thành viên thường đăng bài cho lớp -> 403
