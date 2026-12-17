"""Điểm vào của server DueSoon. Chạy local:  uvicorn app.main:app --reload
Swagger: http://localhost:8000/docs   Owner: Tú.
"""
from contextlib import asynccontextmanager

from fastapi import FastAPI

from . import models  # noqa: F401  (đăng ký các bảng với Base.metadata)
from .database import Base, engine
from .routers import assignments, auth, courses


@asynccontextmanager
async def lifespan(_: FastAPI):
    # Đơn giản cho đồ án: tự tạo bảng khi khởi động. (Dự án lớn nên dùng Alembic.)
    Base.metadata.create_all(bind=engine)
    yield


app = FastAPI(title="DueSoon API", version="0.1.0", lifespan=lifespan)

app.include_router(auth.router)
app.include_router(assignments.router)
app.include_router(courses.router)


@app.get("/health", tags=["health"])
def health() -> dict[str, str]:
    return {"status": "ok"}
