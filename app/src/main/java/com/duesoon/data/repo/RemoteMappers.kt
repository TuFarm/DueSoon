package com.duesoon.data.repo

import com.duesoon.data.local.AssignmentEntity
import com.duesoon.data.local.CourseEntity
import com.duesoon.data.local.SyncState
import com.duesoon.data.remote.dto.AssignmentDto
import com.duesoon.data.remote.dto.CourseDto
import java.time.Instant

fun AssignmentDto.toEntity() = AssignmentEntity(
    id = id,
    title = title,
    note = note,
    dueAt = Instant.parse(dueAt),
    courseId = courseId,
    completed = completed,
    updatedAt = Instant.parse(updatedAt),
    syncState = SyncState.SYNCED,
)

fun CourseDto.toEntity() = CourseEntity(id, name, code, joinCode, isOwner)
