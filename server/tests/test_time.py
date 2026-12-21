"""Thời gian phải luôn là UTC và JSON phải có "Z" (app đọc bằng java.time.Instant.parse)."""
from datetime import datetime, timedelta, timezone

from app import models
from app.database import SessionLocal
from app.schemas import StatusUpdate


def test_db_returns_utc_aware_datetime():
    vn_time = datetime(2026, 12, 20, 23, 59, tzinfo=timezone(timedelta(hours=7)))
    with SessionLocal() as db:
        user = models.User(email="a@example.com", password_hash="x", display_name="A")
        user.created_at = vn_time
        db.add(user)
        db.commit()
        user_id = user.id

    with SessionLocal() as db:
        created_at = db.get(models.User, user_id).created_at

    assert created_at.tzinfo is not None
    assert created_at == datetime(2026, 12, 20, 16, 59, tzinfo=timezone.utc)


def test_schema_converts_to_utc_and_serializes_with_z():
    body = StatusUpdate(completed=True, updated_at="2026-12-17T16:30:00+07:00")
    assert body.model_dump_json() == '{"completed":true,"updated_at":"2026-12-17T09:30:00Z"}'


def test_schema_treats_missing_timezone_as_utc():
    body = StatusUpdate(completed=True, updated_at="2026-12-17T09:30:00")
    assert body.updated_at == datetime(2026, 12, 17, 9, 30, tzinfo=timezone.utc)
