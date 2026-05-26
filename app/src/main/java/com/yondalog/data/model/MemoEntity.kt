package com.yondalog.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "memos")
data class MemoEntity(
    @PrimaryKey val id: String,
    val body: String,
    val tagName: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
