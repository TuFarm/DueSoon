package com.duesoon.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.duesoon.data.model.Course

/** Bảng lớp học trong Room (Phụ lục A). Owner: Trí. */
@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val joinCode: String,
    val isOwner: Boolean,
)

fun CourseEntity.toModel() = Course(id, name, code, joinCode, isOwner)

fun Course.toEntity() = CourseEntity(id, name, code, joinCode, isOwner)
