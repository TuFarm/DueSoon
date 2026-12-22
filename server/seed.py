"""Dữ liệu demo: 3 tài khoản, 1 lớp chung, 8 bài tập. Owner: Tú.

Chạy (trong thư mục server/, đã có .env hoặc biến môi trường DATABASE_URL):
    python seed.py

Chạy lại bao nhiêu lần cũng được (idempotent):
- Tài khoản và lớp demo đã có thì giữ nguyên id (token/app đang đăng nhập vẫn dùng được),
  chỉ đặt lại mật khẩu và tên.
- Bài demo có id cố định, mỗi lần chạy hạn nộp được tính lại theo giờ hiện tại và
  server_updated_at = bây giờ -> app đang mở sẽ nhận bản mới ở lần đồng bộ sau.
  Nên chạy lại ngay trước khi quay video để có bài "sắp đến hạn trong 24h".

Mật khẩu demo mặc định là "demo1234", đổi bằng biến môi trường SEED_PASSWORD.
"""
import os
import uuid
from datetime import datetime, timedelta

from sqlalchemy import select
from sqlalchemy.orm import Session

from app import models
from app.database import Base, SessionLocal, engine
from app.models import utc_now
from app.security import hash_password

DEMO_JOIN_CODE = "MAD26A"
_NAMESPACE = uuid.UUID("6d1f3c52-5a8e-4f0b-9a57-2f1d0c8e7b10")  # để sinh id cố định

# key -> (email, tên hiển thị)
DEMO_USERS = {
    "owner": ("tu.demo@example.com", "Tú"),
    "khoi": ("khoi.demo@example.com", "Khôi"),
    "dang": ("dang.demo@example.com", "Đăng"),
}

# (key, tiêu đề, ghi chú, hạn nộp tính từ bây giờ, chủ bài, thuộc lớp demo?)
DEMO_ASSIGNMENTS = [
    ("lab4", "Lab 4 – Navigation Compose", "Nộp file APK + link GitHub", timedelta(days=-1), "owner", True),
    ("lab5", "Lab 5 – Room & offline-first", "Nộp trên Blackboard", timedelta(hours=20), "owner", True),
    ("milestone2", "Project – Milestone 2", "Demo app trên lớp, mỗi nhóm 10 phút", timedelta(days=3), "owner", True),
    ("quiz3", "Quiz 3 – Kotlin Coroutines", "Online, 30 phút", timedelta(days=6), "owner", True),
    ("se_review", "Ôn tập giữa kỳ Software Engineering", "Chương 1–5", timedelta(days=2), "owner", False),
    ("register", "Đăng ký học phần HK2", "", timedelta(days=10), "owner", False),
    ("dsa", "Bài tập Data Structures – Tuần 9", "Cây nhị phân tìm kiếm", timedelta(hours=12), "khoi", False),
    ("db_reading", "Đọc chương 7 – Database Systems", "", timedelta(days=5), "dang", False),
]

# Ai đã đánh dấu xong bài nào -> owner thấy tiến độ khác nhau ở màn thành viên.
DEMO_COMPLETED = [("khoi", "lab4"), ("dang", "lab4"), ("dang", "lab5")]


def _demo_id(key: str) -> str:
    return str(uuid.uuid5(_NAMESPACE, key))


def _upsert_user(db: Session, email: str, name: str, password_hash: str) -> models.User:
    user = db.scalar(select(models.User).where(models.User.email == email))
    if user is None:
        user = models.User(email=email, display_name=name, password_hash=password_hash)
        db.add(user)
    else:
        user.display_name = name
        user.password_hash = password_hash
    db.flush()
    return user


def _upsert_course(db: Session, owner: models.User) -> models.Course:
    course = db.scalar(select(models.Course).where(models.Course.join_code == DEMO_JOIN_CODE))
    if course is None:
        course = models.Course(
            name="Mobile App Development", code="IT133IU", join_code=DEMO_JOIN_CODE, owner_id=owner.id
        )
        db.add(course)
        db.flush()
    elif course.owner_id != owner.id:
        raise SystemExit(f"Mã {DEMO_JOIN_CODE} đang thuộc lớp của người khác, không ghi đè.")
    return course


def _ensure_member(db: Session, course: models.Course, user: models.User, role: str) -> None:
    if db.get(models.CourseMember, (course.id, user.id)) is None:
        db.add(models.CourseMember(course_id=course.id, user_id=user.id, role=role))


def seed(db: Session, now: datetime | None = None) -> dict[str, str]:
    """Tạo/cập nhật dữ liệu demo. Trả về {key: user_id} và "course" -> course_id."""
    now = now or utc_now()
    password_hash = hash_password(os.getenv("SEED_PASSWORD", "demo1234"))

    users = {key: _upsert_user(db, email, name, password_hash) for key, (email, name) in DEMO_USERS.items()}
    course = _upsert_course(db, users["owner"])
    _ensure_member(db, course, users["owner"], "OWNER")
    _ensure_member(db, course, users["khoi"], "MEMBER")
    _ensure_member(db, course, users["dang"], "MEMBER")

    for key, title, note, due_in, owner_key, in_course in DEMO_ASSIGNMENTS:
        assignment = db.get(models.Assignment, _demo_id(key))
        if assignment is None:
            assignment = models.Assignment(id=_demo_id(key))
            db.add(assignment)
        assignment.title = title
        assignment.note = note
        assignment.due_at = (now + due_in).replace(second=0, microsecond=0)
        assignment.course_id = course.id if in_course else None
        assignment.owner_id = users[owner_key].id
        assignment.updated_at = now
        assignment.server_updated_at = now
        assignment.deleted = False
    db.flush()

    for user_key, assignment_key in DEMO_COMPLETED:
        key = (_demo_id(assignment_key), users[user_key].id)
        status = db.get(models.AssignmentStatus, key)
        if status is None:
            status = models.AssignmentStatus(assignment_id=key[0], user_id=key[1])
            db.add(status)
        status.completed = True
        status.updated_at = now
        status.server_updated_at = now

    db.commit()
    return {**{key: user.id for key, user in users.items()}, "course": course.id}


def main() -> None:
    Base.metadata.create_all(bind=engine)
    with SessionLocal() as db:
        seed(db)
    password = "SEED_PASSWORD" if os.getenv("SEED_PASSWORD") else "demo1234"
    print("Đã tạo dữ liệu demo.")
    for email, name in DEMO_USERS.values():
        print(f"  {name:5} {email}  (mật khẩu: {password})")
    print(f"  Lớp Mobile App Development – mã tham gia {DEMO_JOIN_CODE}")


if __name__ == "__main__":
    main()
