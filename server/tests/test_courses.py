"""API lớp học: tạo lớp, tham gia bằng mã, danh sách lớp, thành viên + tiến độ, quyền owner."""
import re
import uuid

from app.routers import courses as courses_router


def _create(client, headers, name="Mobile App Development", code="IT133IU"):
    response = client.post("/courses", json={"name": name, "code": code}, headers=headers)
    assert response.status_code == 201, response.text
    return response.json()


def _join(client, headers, join_code):
    return client.post("/courses/join", json={"join_code": join_code}, headers=headers)


def _put_assignment(client, headers, course_id, title="Lab 3"):
    assignment_id = str(uuid.uuid4())
    body = {
        "title": title,
        "note": "",
        "due_at": "2026-12-20T16:59:00Z",
        "course_id": course_id,
        "updated_at": "2026-12-17T08:00:00Z",
    }
    return client.put(f"/assignments/{assignment_id}", json=body, headers=headers)


def _mark_done(client, headers, assignment_id):
    body = {"completed": True, "updated_at": "2026-12-17T09:00:00Z"}
    response = client.put(f"/assignments/{assignment_id}/status", json=body, headers=headers)
    assert response.status_code == 204


# ---------- Tạo lớp ----------
def test_create_course_returns_join_code_and_owner(client, make_user):
    owner = make_user()
    course = _create(client, owner)
    assert re.fullmatch(r"[A-Z0-9]{6}", course["join_code"])
    assert course["is_owner"] is True
    assert course["name"] == "Mobile App Development"

    listed = client.get("/courses", headers=owner).json()
    assert listed == [course]


def test_create_course_blank_name_returns_422(client, make_user):
    owner = make_user()
    response = client.post("/courses", json={"name": "  ", "code": "IT133IU"}, headers=owner)
    assert response.status_code == 422


def test_join_code_retries_when_taken(client, make_user, monkeypatch):
    owner = make_user()
    first = _create(client, owner)
    codes = iter([first["join_code"], "NEW001"])  # lần đầu trùng, lần sau mới
    monkeypatch.setattr(courses_router, "generate_join_code", lambda: next(codes))

    second = _create(client, owner, name="Lớp 2")
    assert second["join_code"] == "NEW001"


def test_requires_login(client):
    assert client.get("/courses").status_code == 401


# ---------- Tham gia lớp ----------
def test_join_with_code_lists_course_as_member(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course = _create(client, owner)

    response = _join(client, member, course["join_code"].lower())  # không phân biệt hoa/thường
    assert response.status_code == 200
    assert response.json()["is_owner"] is False
    assert [c["id"] for c in client.get("/courses", headers=member).json()] == [course["id"]]


def test_join_wrong_code_returns_404(client, make_user):
    """Bắt buộc: tham gia lớp bằng mã sai -> 404."""
    member = make_user("khoi@example.com")
    assert _join(client, member, "ZZZZZZ").status_code == 404


def test_join_twice_returns_409(client, make_user):
    """Bắt buộc: tham gia lần hai -> 409."""
    owner = make_user()
    member = make_user("khoi@example.com")
    code = _create(client, owner)["join_code"]
    assert _join(client, member, code).status_code == 200
    assert _join(client, member, code).status_code == 409


def test_owner_joining_own_course_returns_409(client, make_user):
    owner = make_user()
    code = _create(client, owner)["join_code"]
    assert _join(client, owner, code).status_code == 409


def test_join_code_wrong_length_returns_422(client, make_user):
    member = make_user("khoi@example.com")
    assert _join(client, member, "ABC").status_code == 422


def test_outsider_does_not_see_course(client, make_user):
    owner = make_user()
    outsider = make_user("la@example.com")
    _create(client, owner)
    assert client.get("/courses", headers=outsider).json() == []


# ---------- Đăng bài cho lớp ----------
def test_member_posting_to_course_returns_403(client, make_user):
    """Bắt buộc: thành viên thường đăng bài cho lớp -> 403."""
    owner = make_user()
    member = make_user("khoi@example.com")
    course = _create(client, owner)
    _join(client, member, course["join_code"])
    assert _put_assignment(client, member, course["id"]).status_code == 403


def test_owner_post_reaches_member(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course = _create(client, owner)
    _join(client, member, course["join_code"])

    posted = _put_assignment(client, owner, course["id"], title="Lab 4")
    assert posted.status_code == 200
    pulled = client.get("/assignments", headers=member).json()
    assert [(a["title"], a["course_id"]) for a in pulled] == [("Lab 4", course["id"])]


# ---------- Thành viên + tiến độ ----------
def test_members_shows_progress_per_member(client, make_user):
    owner = make_user()
    khoi = make_user("khoi@example.com", name="Khôi")
    dang = make_user("dang@example.com", name="Đăng")
    course = _create(client, owner)
    _join(client, khoi, course["join_code"])
    _join(client, dang, course["join_code"])

    lab3 = _put_assignment(client, owner, course["id"], "Lab 3").json()["id"]
    lab4 = _put_assignment(client, owner, course["id"], "Lab 4").json()["id"]
    removed = _put_assignment(client, owner, course["id"], "Bài đã xoá").json()["id"]
    _mark_done(client, khoi, lab3)
    _mark_done(client, khoi, lab4)
    _mark_done(client, khoi, removed)
    _mark_done(client, dang, lab3)
    client.delete(f"/assignments/{removed}", headers=owner)

    response = client.get(f"/courses/{course['id']}/members", headers=owner)
    assert response.status_code == 200
    progress = {m["display_name"]: (m["role"], m["completed_count"], m["total_count"])
                for m in response.json()}
    assert progress == {
        "Tú": ("OWNER", 0, 2),
        "Khôi": ("MEMBER", 2, 2),  # bài đã xoá không tính
        "Đăng": ("MEMBER", 1, 2),
    }
    assert response.json()[0]["role"] == "OWNER"


def test_members_does_not_count_other_courses_or_personal(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course = _create(client, owner)
    other = _create(client, owner, name="Lớp khác")
    _join(client, member, course["join_code"])
    _join(client, member, other["join_code"])

    _put_assignment(client, owner, course["id"])
    other_id = _put_assignment(client, owner, other["id"]).json()["id"]
    personal_id = _put_assignment(client, member, None).json()["id"]
    _mark_done(client, member, other_id)
    _mark_done(client, member, personal_id)

    members = client.get(f"/courses/{course['id']}/members", headers=owner).json()
    member_row = next(m for m in members if m["role"] == "MEMBER")
    assert (member_row["completed_count"], member_row["total_count"]) == (0, 1)


def test_members_for_non_owner_returns_403(client, make_user):
    owner = make_user()
    member = make_user("khoi@example.com")
    course = _create(client, owner)
    _join(client, member, course["join_code"])
    assert client.get(f"/courses/{course['id']}/members", headers=member).status_code == 403


def test_members_for_unknown_course_returns_404(client, make_user):
    owner = make_user()
    response = client.get(f"/courses/{uuid.uuid4()}/members", headers=owner)
    assert response.status_code == 404
