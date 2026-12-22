"""API đồng bộ bài tập. Owner: Tú. Quy tắc đầy đủ: docs/API.md, mục Assignments.

- GET ?since: bài người dùng THẤY (bài cá nhân của mình + bài của lớp đã tham gia) mà có thay đổi
  sau `since`, GỒM CẢ bản đã xoá mềm. "Thay đổi" tính theo giờ server: bài được sửa, trạng thái
  hoàn thành của chính mình đổi, hoặc mình mới vào lớp (để thấy cả các bài cũ của lớp).
- PUT /{id}: upsert theo UUID do app tạo. Bài lớp: chỉ owner của lớp (403). Bản cũ hơn: bỏ qua.
- DELETE /{id}: xoá mềm (deleted = true). Gọi lại nhiều lần vẫn 204.
- PUT /{id}/status: completed RIÊNG của người gọi (bảng assignment_status), không đụng bài chung.
"""
from datetime import datetime
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Response, status
from sqlalchemy import and_, or_, select
from sqlalchemy.orm import Session

from ..database import get_db
from ..models import Assignment, AssignmentStatus, Course, CourseMember, User, utc_now
from ..schemas import AssignmentOut, AssignmentUpsert, StatusUpdate, UtcDatetime
from ..security import get_current_user

router = APIRouter(prefix="/assignments", tags=["assignments"])


# ---------- Hàm phụ ----------
def _membership(db: Session, course_id: str | None, user: User) -> CourseMember | None:
    if course_id is None:
        return None
    return db.get(CourseMember, (course_id, user.id))


def _can_see(db: Session, assignment: Assignment, user: User) -> bool:
    if assignment.course_id is None:
        return assignment.owner_id == user.id
    return _membership(db, assignment.course_id, user) is not None


def _require_can_edit(db: Session, course_id: str | None, owner_id: str, user: User) -> None:
    """Bài cá nhân: chỉ chủ bài. Bài lớp: chỉ owner của lớp. Sai -> 403, lớp không có -> 404."""
    if course_id is None:
        if owner_id != user.id:
            raise HTTPException(status.HTTP_403_FORBIDDEN, detail="Không có quyền sửa bài này")
        return
    course = db.get(Course, course_id)
    if course is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, detail="Lớp không tồn tại")
    if course.owner_id != user.id:
        raise HTTPException(status.HTTP_403_FORBIDDEN, detail="Chỉ owner của lớp được đăng/sửa bài")


def _to_out(
    assignment: Assignment,
    status_row: AssignmentStatus | None,
    joined_at: datetime | None,
) -> AssignmentOut:
    # updated_at trả về = mốc server mới nhất liên quan tới bài này với người gọi.
    # App lưu lastSyncAt = updated_at lớn nhất nhận được, lần sau gửi lại làm `since`.
    stamps = [assignment.server_updated_at]
    if status_row is not None:
        stamps.append(status_row.server_updated_at)
    if joined_at is not None:
        stamps.append(joined_at)
    return AssignmentOut(
        id=assignment.id,
        title=assignment.title,
        note=assignment.note,
        due_at=assignment.due_at,
        course_id=assignment.course_id,
        owner_id=assignment.owner_id,
        completed=status_row.completed if status_row is not None else False,
        updated_at=max(stamps),
        deleted=assignment.deleted,
    )


def _out_for(db: Session, assignment: Assignment, user: User) -> AssignmentOut:
    membership = _membership(db, assignment.course_id, user)
    return _to_out(
        assignment,
        db.get(AssignmentStatus, (assignment.id, user.id)),
        membership.joined_at if membership is not None else None,
    )


# ---------- Endpoint ----------
@router.get("", response_model=list[AssignmentOut])
def list_changed(
    since: UtcDatetime | None = None,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    stmt = (
        select(Assignment, AssignmentStatus, CourseMember.joined_at)
        .outerjoin(
            AssignmentStatus,
            and_(
                AssignmentStatus.assignment_id == Assignment.id,
                AssignmentStatus.user_id == user.id,
            ),
        )
        .outerjoin(
            CourseMember,
            and_(CourseMember.course_id == Assignment.course_id, CourseMember.user_id == user.id),
        )
        .where(
            or_(
                and_(Assignment.course_id.is_(None), Assignment.owner_id == user.id),
                CourseMember.user_id.is_not(None),  # là thành viên lớp của bài này
            )
        )
        .order_by(Assignment.server_updated_at)
    )
    if since is not None:
        stmt = stmt.where(
            or_(
                Assignment.server_updated_at > since,
                AssignmentStatus.server_updated_at > since,
                CourseMember.joined_at > since,
            )
        )
    return [_to_out(a, s, joined_at) for a, s, joined_at in db.execute(stmt)]


@router.put("/{assignment_id}", response_model=AssignmentOut)
def upsert(
    assignment_id: UUID,
    body: AssignmentUpsert,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    assignment = db.get(Assignment, str(assignment_id))

    if assignment is None:
        _require_can_edit(db, body.course_id, user.id, user)
        assignment = Assignment(
            id=str(assignment_id),
            title=body.title,
            note=body.note,
            due_at=body.due_at,
            course_id=body.course_id,
            owner_id=user.id,
            updated_at=body.updated_at,
            server_updated_at=utc_now(),
            deleted=False,
        )
        db.add(assignment)
        db.commit()
    else:
        # course_id của bài đã có không đổi được -> kiểm tra quyền theo giá trị trên server.
        _require_can_edit(db, assignment.course_id, assignment.owner_id, user)
        if body.updated_at > assignment.updated_at:  # bản mới hơn thắng
            assignment.title = body.title
            assignment.note = body.note
            assignment.due_at = body.due_at
            assignment.updated_at = body.updated_at
            assignment.server_updated_at = utc_now()
            assignment.deleted = False  # sửa sau khi xoá = khôi phục
            db.commit()
        # Bản gửi lên cũ hơn: không ghi, trả bản hiện tại để app cập nhật lại Room.

    return _out_for(db, assignment, user)


@router.delete("/{assignment_id}", status_code=204)
def soft_delete(
    assignment_id: UUID,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    assignment = db.get(Assignment, str(assignment_id))
    if assignment is None or assignment.deleted:
        return Response(status_code=204)  # xoá lặp lại không lỗi, SyncWorker đẩy lại an toàn

    _require_can_edit(db, assignment.course_id, assignment.owner_id, user)
    now = utc_now()
    assignment.deleted = True
    assignment.updated_at = now  # bản sửa cũ hơn lúc xoá sẽ không làm bài sống lại
    assignment.server_updated_at = now
    db.commit()
    return Response(status_code=204)


@router.put("/{assignment_id}/status", status_code=204)
def update_status(
    assignment_id: UUID,
    body: StatusUpdate,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    assignment = db.get(Assignment, str(assignment_id))
    if assignment is None or not _can_see(db, assignment, user):
        raise HTTPException(status.HTTP_404_NOT_FOUND, detail="Không tìm thấy bài tập")
    if assignment.deleted:
        return Response(status_code=204)  # bài đã xoá: bỏ qua, không bắt app thử lại

    row = db.get(AssignmentStatus, (assignment.id, user.id))
    if row is None:
        db.add(
            AssignmentStatus(
                assignment_id=assignment.id,
                user_id=user.id,
                completed=body.completed,
                updated_at=body.updated_at,
                server_updated_at=utc_now(),
            )
        )
        db.commit()
    elif body.updated_at > row.updated_at:  # bản mới hơn thắng
        row.completed = body.completed
        row.updated_at = body.updated_at
        row.server_updated_at = utc_now()
        db.commit()
    # Chỉ sửa dòng của người gọi; bài chung (assignments) giữ nguyên để không "báo sửa" cho cả lớp.
    return Response(status_code=204)
