"""API bài tập: quyền, "bản mới hơn thắng", xoá mềm, trạng thái riêng, đồng bộ theo `since`.

Router lớp học chưa có (giai đoạn 4) nên lớp + thành viên được tạo thẳng trong DB.
"""
import uuid
from datetime import datetime, timedelta, timezone

from app import models
from app.database import SessionLocal

T0 = datetime(2026, 12, 17, 8, 0, tzinfo=timezone.utc)


def _iso(t: datetime) -> str:
    return t.isoformat().replace("+00:00", "Z")


def _body(title="Lab 3", updated_at=T0, course_id=None, **extra):
    return {
        "title": title,
        "note": "Nộp trên Blackboard",
        "due_at": "2026-12-20T16:59:00Z",
        "course_id": course_id,
        "updated_at": _iso(updated_at),
        **extra,
    }


def _user_id(client, headers) -> str:
    return client.get("/me", headers=headers).json()["id"]


def _make_course(owner_id: str, *member_ids: str, joined_at: datetime | None = None) -> str:
    course_id = str(uuid.uuid4())
    with SessionLocal() as db:
        db.add(models.Course(id=course_id, name="Mobile", code="IT133IU", join_code="MAD26A",
                             owner_id=owner_id))
        db.add(models.CourseMember(course_id=course_id, user_id=owner_id, role="OWNER"))
        for member_id in member_ids:
            member = models.CourseMember(course_id=course_id, user_id=member_id, role="MEMBER")
            if joined_at is not None:
                member.joined_at = joined_at
            db.add(member)
        db.commit()
    return course_id


def _put(client, headers, assignment_id=None, **body):
    assignment_id = assignment_id or str(uuid.uuid4())
    return client.put(f"/assignments/{assignment_id}", json=_body(**body), headers=headers)


def _pull(client, headers, since: str | None = None):
    params = {"since": since} if since else {}
    response = client.get("/assignments", params=params, headers=headers)
    assert response.status_code == 200, response.text
    return response.json()


def _parse(value: str) -> datetime:
    return datetime.fromisoformat(value)


def _latest(items) -> str:
    """Giống app: lastSyncAt = updated_at lớn nhất (so theo thời gian, không so chuỗi)."""
    return max((item["updated_at"] for item in items), key=_parse)


# ---------- Bài cá nhân ----------
def test_create_personal_assignment_and_pull_it(client, make_user):
    tu = make_user()
    created = _put(client, tu, title="Lab 3")
    assert created.status_code == 200
    body = created.json()
    assert body["title"] == "Lab 3"
    assert body["owner_id"] == _user_id(client, tu)
    assert body["completed"] is False
    assert body["deleted"] is False
    assert body["updated_at"].endswith("Z")

    items = _pull(client, tu)
    assert [item["id"] for item in items] == [body["id"]]


def test_personal_assignment_is_private(client, make_user):
    tu = make_user()
    khoi = make_user("khoi@example.com")
    assignment_id = _put(client, tu).json()["id"]

    assert _pull(client, khoi) == []
    assert _put(client, khoi, assignment_id, updated_at=T0 + timedelta(hours=1)).status_code == 403
    assert client.delete(f"/assignments/{assignment_id}", headers=khoi).status_code == 403
    status_body = {"completed": True, "updated_at": _iso(T0)}
    response = client.put(f"/assignments/{assignment_id}/status", json=status_body, headers=khoi)
    assert response.status_code == 404


def test_newer_update_wins(client, make_user):
    tu = make_user()
    assignment_id = _put(client, tu, title="Cũ").json()["id"]
    updated = _put(client, tu, assignment_id, title="Mới", updated_at=T0 + timedelta(minutes=5))
    assert updated.json()["title"] == "Mới"


def test_stale_update_is_ignored_and_returns_server_version(client, make_user):
    tu = make_user()
    assignment_id = _put(client, tu, title="Mới", updated_at=T0 + timedelta(minutes=5)).json()["id"]
    stale = _put(client, tu, assignment_id, title="Cũ", updated_at=T0)
    assert stale.status_code == 200
    assert stale.json()["title"] == "Mới"
    assert _pull(client, tu)[0]["title"] == "Mới"


def test_invalid_id_returns_422(client, make_user):
    tu = make_user()
    assert _put(client, tu, "khong-phai-uuid").status_code == 422


def test_requires_login(client):
    assert client.get("/assignments").status_code == 401


# ---------- Xoá mềm ----------
def test_soft_delete_is_returned_by_pull_and_is_idempotent(client, make_user):
    tu = make_user()
    assignment_id = _put(client, tu).json()["id"]
    cursor = _latest(_pull(client, tu))

    assert client.delete(f"/assignments/{assignment_id}", headers=tu).status_code == 204
    assert client.delete(f"/assignments/{assignment_id}", headers=tu).status_code == 204
    assert client.delete(f"/assignments/{uuid.uuid4()}", headers=tu).status_code == 204

    changed = _pull(client, tu, since=cursor)
    assert [(item["id"], item["deleted"]) for item in changed] == [(assignment_id, True)]


def test_edit_made_before_delete_does_not_revive(client, make_user):
    tu = make_user()
    assignment_id = _put(client, tu).json()["id"]
    client.delete(f"/assignments/{assignment_id}", headers=tu)
    # Bản sửa offline từ trước lúc xoá (T0 + 1 phút), giờ mới đẩy lên.
    response = _put(client, tu, assignment_id, updated_at=T0 + timedelta(minutes=1))
    assert response.json()["deleted"] is True


# ---------- Bài của lớp ----------
def test_member_sees_course_assignment(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course_id = _make_course(_user_id(client, owner), _user_id(client, member))

    assert _put(client, owner, course_id=course_id).status_code == 200
    items = _pull(client, member)
    assert len(items) == 1
    assert items[0]["course_id"] == course_id


def test_member_cannot_post_to_course_returns_403(client, make_user):
    """Bắt buộc: thành viên thường đăng bài cho lớp -> 403."""
    owner = make_user()
    member = make_user("khoi@example.com")
    course_id = _make_course(_user_id(client, owner), _user_id(client, member))

    assert _put(client, member, course_id=course_id).status_code == 403


def test_member_cannot_edit_or_delete_course_assignment(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course_id = _make_course(_user_id(client, owner), _user_id(client, member))
    assignment_id = _put(client, owner, course_id=course_id).json()["id"]

    later = T0 + timedelta(hours=1)
    assert _put(client, member, assignment_id, course_id=course_id, updated_at=later).status_code == 403
    assert client.delete(f"/assignments/{assignment_id}", headers=member).status_code == 403


def test_post_to_unknown_course_returns_404(client, make_user):
    tu = make_user()
    assert _put(client, tu, course_id=str(uuid.uuid4())).status_code == 404


def test_outsider_does_not_see_course_assignment(client, make_user):
    owner = make_user()
    outsider = make_user("la@example.com")
    course_id = _make_course(_user_id(client, owner))
    _put(client, owner, course_id=course_id)
    assert _pull(client, outsider) == []


def test_course_id_of_existing_assignment_cannot_change(client, make_user):
    owner = make_user()
    course_id = _make_course(_user_id(client, owner))
    assignment_id = _put(client, owner, course_id=course_id).json()["id"]
    moved = _put(client, owner, assignment_id, course_id=None, updated_at=T0 + timedelta(hours=1))
    assert moved.json()["course_id"] == course_id


# ---------- Trạng thái hoàn thành ----------
def test_status_is_per_user(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course_id = _make_course(_user_id(client, owner), _user_id(client, member))
    assignment_id = _put(client, owner, course_id=course_id).json()["id"]

    done = {"completed": True, "updated_at": _iso(T0 + timedelta(minutes=1))}
    assert client.put(f"/assignments/{assignment_id}/status", json=done, headers=member).status_code == 204

    assert _pull(client, member)[0]["completed"] is True
    assert _pull(client, owner)[0]["completed"] is False


def test_status_change_does_not_show_as_edit_to_others(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course_id = _make_course(_user_id(client, owner), _user_id(client, member))
    assignment_id = _put(client, owner, course_id=course_id).json()["id"]
    owner_cursor = _latest(_pull(client, owner))

    done = {"completed": True, "updated_at": _iso(T0 + timedelta(minutes=1))}
    client.put(f"/assignments/{assignment_id}/status", json=done, headers=member)

    assert _pull(client, owner, since=owner_cursor) == []


def test_status_change_on_device_a_reaches_device_b(client, make_user):
    tu = make_user()
    assignment_id = _put(client, tu).json()["id"]
    device_b_cursor = _latest(_pull(client, tu))

    # Máy A đánh dấu xong.
    done = {"completed": True, "updated_at": _iso(T0 + timedelta(minutes=1))}
    client.put(f"/assignments/{assignment_id}/status", json=done, headers=tu)

    changed = _pull(client, tu, since=device_b_cursor)
    assert [(item["id"], item["completed"]) for item in changed] == [(assignment_id, True)]
    assert _parse(changed[0]["updated_at"]) > _parse(device_b_cursor)


def test_stale_status_is_ignored(client, make_user):
    tu = make_user()
    assignment_id = _put(client, tu).json()["id"]
    url = f"/assignments/{assignment_id}/status"
    client.put(url, json={"completed": True, "updated_at": _iso(T0 + timedelta(minutes=5))}, headers=tu)
    client.put(url, json={"completed": False, "updated_at": _iso(T0)}, headers=tu)
    assert _pull(client, tu)[0]["completed"] is True


def test_status_on_deleted_assignment_is_ignored(client, make_user):
    tu = make_user()
    assignment_id = _put(client, tu).json()["id"]
    client.delete(f"/assignments/{assignment_id}", headers=tu)
    done = {"completed": True, "updated_at": _iso(T0 + timedelta(hours=1))}
    assert client.put(f"/assignments/{assignment_id}/status", json=done, headers=tu).status_code == 204
    assert _pull(client, tu)[0]["completed"] is False


# ---------- Đồng bộ theo `since` ----------
def test_since_returns_only_changes(client, make_user):
    tu = make_user()
    first = _put(client, tu, title="Bài 1").json()["id"]
    cursor = _latest(_pull(client, tu))
    second = _put(client, tu, title="Bài 2").json()["id"]

    changed = _pull(client, tu, since=cursor)
    assert [item["id"] for item in changed] == [second]
    assert first != second


def test_edit_made_offline_long_ago_is_still_pulled(client, make_user):
    """Sửa offline lúc 10:00 nhưng 12:00 mới đẩy lên: máy khác đã đồng bộ tới 11:00 vẫn phải nhận được."""
    tu = make_user()
    _put(client, tu, title="Bài 1")
    cursor = _latest(_pull(client, tu))

    long_ago = datetime.now(timezone.utc) - timedelta(days=2)
    offline_id = _put(client, tu, title="Sửa offline", updated_at=long_ago).json()["id"]

    assert [item["id"] for item in _pull(client, tu, since=cursor)] == [offline_id]


def test_member_joining_late_gets_old_course_assignments(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    member_id = _user_id(client, member)

    # 1. Lớp đã có bài từ trước.
    course_id = _make_course(_user_id(client, owner))
    old_id = _put(client, owner, course_id=course_id).json()["id"]
    # 2. Thành viên đồng bộ bài riêng -> mốc đồng bộ của họ đã vượt qua giờ server của bài lớp.
    _put(client, member, title="Bài riêng")
    cursor = _latest(_pull(client, member))
    # 3. Sau đó mới vào lớp.
    with SessionLocal() as db:
        db.add(models.CourseMember(course_id=course_id, user_id=member_id, role="MEMBER"))
        db.commit()

    changed = _pull(client, member, since=cursor)
    assert [item["id"] for item in changed] == [old_id]
    assert _parse(changed[0]["updated_at"]) > _parse(cursor)
    # Lần đồng bộ sau không nhận lại.
    assert _pull(client, member, since=_latest(changed)) == []


def test_since_accepts_other_timezones(client, make_user):
    tu = make_user()
    _put(client, tu)
    future_vn = (datetime.now(timezone.utc) + timedelta(hours=1)).astimezone(
        timezone(timedelta(hours=7))
    )
    assert _pull(client, tu, since=future_vn.isoformat()) == []
