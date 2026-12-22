"""API lớp học chung. Owner: Tú. Quy tắc đầy đủ: docs/API.md, mục Courses.

- POST /courses: tạo lớp, sinh join_code 6 ký tự A-Z0-9 không trùng (thử lại nếu trùng),
  người tạo thành OWNER.
- POST /courses/join: mã sai -> 404, đã là thành viên -> 409. Mã không phân biệt hoa/thường.
- GET /courses: các lớp đã tham gia (kèm is_owner).
- GET /courses/{id}/members: chỉ owner (403), mỗi thành viên kèm số bài đã hoàn thành.
"""
import secrets
import string

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from ..database import get_db
from ..models import Assignment, AssignmentStatus, Course, CourseMember, User
from ..schemas import CourseCreate, CourseOut, JoinCourseRequest, MemberOut
from ..security import get_current_user

router = APIRouter(prefix="/courses", tags=["courses"])

JOIN_CODE_ALPHABET = string.ascii_uppercase + string.digits
JOIN_CODE_LENGTH = 6
MAX_CODE_ATTEMPTS = 10  # 36^6 ≈ 2,2 tỷ mã, trùng 10 lần liền gần như không thể


def generate_join_code() -> str:
    # secrets (không phải random) để mã khó đoán.
    return "".join(secrets.choice(JOIN_CODE_ALPHABET) for _ in range(JOIN_CODE_LENGTH))


def _to_out(course: Course, user: User) -> CourseOut:
    return CourseOut(
        id=course.id,
        name=course.name,
        code=course.code,
        join_code=course.join_code,
        is_owner=course.owner_id == user.id,
    )


@router.post("", response_model=CourseOut, status_code=201)
def create_course(
    body: CourseCreate,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    for _ in range(MAX_CODE_ATTEMPTS):
        join_code = generate_join_code()
        if db.scalar(select(Course.id).where(Course.join_code == join_code)) is not None:
            continue  # mã đã có lớp dùng -> sinh mã khác

        course = Course(name=body.name, code=body.code, join_code=join_code, owner_id=user.id)
        db.add(course)
        db.flush()  # để có course.id trước khi thêm thành viên
        db.add(CourseMember(course_id=course.id, user_id=user.id, role="OWNER"))
        try:
            db.commit()
        except IntegrityError:  # hai lớp tạo cùng lúc lấy trùng mã -> thử mã khác
            db.rollback()
            continue
        return _to_out(course, user)

    raise HTTPException(status.HTTP_500_INTERNAL_SERVER_ERROR, detail="Không tạo được mã lớp")


@router.post("/join", response_model=CourseOut)
def join_course(
    body: JoinCourseRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    course = db.scalar(select(Course).where(Course.join_code == body.join_code.upper()))
    if course is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, detail="Mã lớp không đúng")
    if db.get(CourseMember, (course.id, user.id)) is not None:
        raise HTTPException(status.HTTP_409_CONFLICT, detail="Bạn đã ở trong lớp này")

    db.add(CourseMember(course_id=course.id, user_id=user.id, role="MEMBER"))
    try:
        db.commit()
    except IntegrityError:  # bấm "tham gia" hai lần liền
        db.rollback()
        raise HTTPException(status.HTTP_409_CONFLICT, detail="Bạn đã ở trong lớp này")
    # Bài cũ của lớp tự đến ở lần đồng bộ sau (GET /assignments xét cả joined_at).
    return _to_out(course, user)


@router.get("", response_model=list[CourseOut])
def my_courses(user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    courses = db.scalars(
        select(Course)
        .join(CourseMember, CourseMember.course_id == Course.id)
        .where(CourseMember.user_id == user.id)
        .order_by(CourseMember.joined_at)
    )
    return [_to_out(course, user) for course in courses]


@router.get("/{course_id}/members", response_model=list[MemberOut])
def members(
    course_id: str,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    course = db.get(Course, course_id)
    if course is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, detail="Lớp không tồn tại")
    if course.owner_id != user.id:
        raise HTTPException(status.HTTP_403_FORBIDDEN, detail="Chỉ owner của lớp xem được tiến độ")

    active = (Assignment.course_id == course.id, Assignment.deleted.is_(False))
    total = db.scalar(select(func.count()).select_from(Assignment).where(*active))

    # Số bài (chưa xoá) mỗi người đã đánh dấu xong: {user_id: số bài}.
    completed_by_user = dict(
        db.execute(
            select(AssignmentStatus.user_id, func.count())
            .join(Assignment, Assignment.id == AssignmentStatus.assignment_id)
            .where(*active, AssignmentStatus.completed.is_(True))
            .group_by(AssignmentStatus.user_id)
        ).all()
    )

    rows = db.execute(
        select(CourseMember, User)
        .join(User, User.id == CourseMember.user_id)
        .where(CourseMember.course_id == course.id)
        .order_by(CourseMember.joined_at)
    )
    result = [
        MemberOut(
            user_id=member_user.id,
            display_name=member_user.display_name,
            email=member_user.email,
            role=member.role,
            completed_count=completed_by_user.get(member_user.id, 0),
            total_count=total,
        )
        for member, member_user in rows
    ]
    result.sort(key=lambda m: m.role != "OWNER")  # owner lên đầu, còn lại theo thứ tự vào lớp
    return result
