"""API đồng bộ bài tập. Owner: Tú – tuần 2.

Quy tắc:
- GET ?since: bài cá nhân + bài của mọi lớp đã tham gia, updated_at > since, GỒM CẢ bản đã xoá mềm.
  Mỗi item kèm `completed` của người dùng hiện tại (bảng assignment_status).
- PUT /{id}: upsert theo UUID do app gửi lên. Bài có course_id: chỉ owner của lớp (403 nếu không).
- DELETE /{id}: xoá mềm (deleted = true, cập nhật updated_at).
- PUT /{id}/status: cập nhật completed của người dùng hiện tại.
"""
from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException, status

from ..models import User
from ..schemas import AssignmentOut, AssignmentUpsert, StatusUpdate
from ..security import get_current_user

router = APIRouter(prefix="/assignments", tags=["assignments"])


def _todo() -> HTTPException:
    return HTTPException(status.HTTP_501_NOT_IMPLEMENTED, detail="TODO (Tú – tuần 2)")


@router.get("", response_model=list[AssignmentOut])
def list_changed(since: datetime | None = None, user: User = Depends(get_current_user)):
    raise _todo()


@router.put("/{assignment_id}", response_model=AssignmentOut)
def upsert(assignment_id: str, body: AssignmentUpsert, user: User = Depends(get_current_user)):
    raise _todo()


@router.delete("/{assignment_id}", status_code=204)
def soft_delete(assignment_id: str, user: User = Depends(get_current_user)):
    raise _todo()


@router.put("/{assignment_id}/status", status_code=204)
def update_status(assignment_id: str, body: StatusUpdate, user: User = Depends(get_current_user)):
    raise _todo()
