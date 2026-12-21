"""Đăng ký, đăng nhập, /me và kiểm tra token."""
from datetime import datetime, timedelta, timezone

import pytest
from jose import jwt

from app import models
from app.database import SessionLocal
from app.security import ALGORITHM, jwt_secret


def _register(client, email="tu@example.com", password="secret123", name="Tú"):
    return client.post(
        "/auth/register", json={"email": email, "password": password, "display_name": name}
    )


def _login(client, email="tu@example.com", password="secret123"):
    return client.post("/auth/login", json={"email": email, "password": password})


def _bearer(token: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {token}"}


# ---------- Đăng ký ----------
def test_register_returns_token_that_works_for_me(client):
    response = _register(client)
    assert response.status_code == 201
    body = response.json()
    assert body["token_type"] == "bearer"

    me = client.get("/me", headers=_bearer(body["access_token"]))
    assert me.status_code == 200
    assert me.json()["email"] == "tu@example.com"
    assert me.json()["display_name"] == "Tú"


def test_register_stores_hash_not_plain_password(client):
    _register(client)
    with SessionLocal() as db:
        user = db.query(models.User).one()
    assert user.password_hash != "secret123"
    assert user.password_hash.startswith("$2b$")


def test_register_duplicate_email_returns_409(client):
    assert _register(client).status_code == 201
    assert _register(client, email="TU@Example.com").status_code == 409


def test_register_short_password_returns_422(client):
    assert _register(client, password="12345").status_code == 422


def test_register_password_over_72_bytes_returns_422(client):
    # 25 chữ "ệ" = 75 byte UTF-8 -> bcrypt không nhận được.
    assert _register(client, password="ệ" * 25).status_code == 422


def test_register_invalid_email_returns_422(client):
    assert _register(client, email="khong-phai-email").status_code == 422


def test_register_blank_display_name_returns_422(client):
    assert _register(client, name="   ").status_code == 422


# ---------- Đăng nhập ----------
def test_login_success(client):
    _register(client)
    response = _login(client, email="Tu@Example.com")
    assert response.status_code == 200
    assert client.get("/me", headers=_bearer(response.json()["access_token"])).status_code == 200


def test_login_wrong_password_returns_401(client):
    _register(client)
    assert _login(client, password="sai-mat-khau").status_code == 401


def test_login_unknown_email_returns_401(client):
    assert _login(client, email="nobody@example.com").status_code == 401


def test_login_very_long_password_returns_401_not_500(client):
    _register(client)
    assert _login(client, password="a" * 200).status_code == 401


# ---------- Token ----------
def test_me_with_garbage_token_returns_401(client):
    assert client.get("/me", headers=_bearer("abc.def.ghi")).status_code == 401


def test_me_with_expired_token_returns_401(client):
    token = _register(client).json()["access_token"]
    user_id = jwt.decode(token, jwt_secret(), algorithms=[ALGORITHM])["sub"]
    past = datetime.now(timezone.utc) - timedelta(days=1)
    expired = jwt.encode({"sub": user_id, "exp": past}, jwt_secret(), algorithm=ALGORITHM)
    assert client.get("/me", headers=_bearer(expired)).status_code == 401


def test_me_with_token_signed_by_other_secret_returns_401(client):
    token = _register(client).json()["access_token"]
    user_id = jwt.decode(token, jwt_secret(), algorithms=[ALGORITHM])["sub"]
    forged = jwt.encode({"sub": user_id}, "khong-phai-secret-that", algorithm=ALGORITHM)
    assert client.get("/me", headers=_bearer(forged)).status_code == 401


def test_me_with_token_of_deleted_user_returns_401(client):
    token = _register(client).json()["access_token"]
    with SessionLocal() as db:
        db.query(models.User).delete()
        db.commit()
    assert client.get("/me", headers=_bearer(token)).status_code == 401


def test_missing_jwt_secret_is_a_hard_error(monkeypatch):
    monkeypatch.delenv("JWT_SECRET", raising=False)
    with pytest.raises(RuntimeError):
        jwt_secret()
