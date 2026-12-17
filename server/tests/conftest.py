import os

# Test dùng SQLite trong file tạm, không đụng MySQL thật. Phải đặt TRƯỚC khi import app.
os.environ.setdefault("DATABASE_URL", "sqlite:///./test_duesoon.db")
os.environ.setdefault("JWT_SECRET", "test-secret")
