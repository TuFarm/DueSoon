"""seed.py: tạo đủ dữ liệu demo, chạy lại không nhân đôi, tài khoản demo đăng nhập được."""
from sqlalchemy import func, select

import seed
from app import models
from app.database import SessionLocal


def _count(db, model) -> int:
    return db.scalar(select(func.count()).select_from(model))


def test_seed_creates_demo_data_and_is_idempotent():
    with SessionLocal() as db:
        first = seed.seed(db)
    with SessionLocal() as db:
        second = seed.seed(db)
        assert _count(db, models.User) == 3
        assert _count(db, models.Course) == 1
        assert _count(db, models.CourseMember) == 3
        assert _count(db, models.Assignment) == 8
        assert _count(db, models.AssignmentStatus) == 3
    assert first == second  # chạy lại giữ nguyên id -> app đang đăng nhập không bị đá ra


def test_demo_accounts_work_end_to_end(client):
    with SessionLocal() as db:
        seed.seed(db)

    def login(email):
        response = client.post("/auth/login", json={"email": email, "password": "demo1234"})
        assert response.status_code == 200
        return {"Authorization": f"Bearer {response.json()['access_token']}"}

    owner = login("tu.demo@example.com")
    khoi = login("khoi.demo@example.com")

    course = client.get("/courses", headers=owner).json()
    assert [(c["join_code"], c["is_owner"]) for c in course] == [("MAD26A", True)]

    # Khôi thấy 4 bài lớp + 1 bài riêng, Lab 4 đã xong.
    titles = {a["title"]: a["completed"] for a in client.get("/assignments", headers=khoi).json()}
    assert len(titles) == 5
    assert titles["Lab 4 – Navigation Compose"] is True

    members = client.get(f"/courses/{course[0]['id']}/members", headers=owner).json()
    progress = {m["display_name"]: m["completed_count"] for m in members}
    assert progress == {"Tú": 0, "Khôi": 1, "Đăng": 2}
