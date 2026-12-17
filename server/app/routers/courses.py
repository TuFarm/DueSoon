"""API lớp học chung. Owner: Tú – tuần 3.

- POST /courses: tạo lớp, sinh join_code 6 ký tự A-Z0-9 không trùng (thử lại nếu trùng),
  người tạo thành OWNER.
- POST /courses/join: mã sai -> 404, đã là thành viên -> 409.
- GET /courses: các lớp đã tham gia (kèm is_owner).
- GET /courses/{id}/members: chỉ owner (403), mỗi thành viên kèm số bài đã hoàn thành.
"""
from fastapi import APIRouter, Depends, HTTPException, status

from ..models import User
from ..schemas import CourseCreate, CourseOut, JoinCourseRequest, MemberOut
from ..security import get_current_user

router = APIRouter(prefix="/courses", tags=["courses"])


def _todo() -> HTTPException:
    return HTTPException(status.HTTP_501_NOT_IMPLEMENTED, detail="TODO (Tú – tuần 3)")


@router.post("", response_model=CourseOut, status_code=201)
def create_course(body: CourseCreate, user: User = Depends(get_current_user)):
    raise _todo()


@router.post("/join", response_model=CourseOut)
def join_course(body: JoinCourseRequest, user: User = Depends(get_current_user)):
    raise _todo()


@router.get("", response_model=list[CourseOut])
def my_courses(user: User = Depends(get_current_user)):
    raise _todo()


@router.get("/{course_id}/members", response_model=list[MemberOut])
def members(course_id: str, user: User = Depends(get_current_user)):
    raise _todo()
