package com.duesoon.data.local

/**
 * Trạng thái đồng bộ của một bản ghi trong Room.
 *
 * - [SYNCED]: giống với server.
 * - [PENDING]: đã sửa ở máy, chờ SyncWorker đẩy lên.
 * - [DELETED]: đã xoá ở máy (xoá mềm), chờ đẩy lệnh xoá lên server. UI không hiển thị.
 */
enum class SyncState { SYNCED, PENDING, DELETED }
