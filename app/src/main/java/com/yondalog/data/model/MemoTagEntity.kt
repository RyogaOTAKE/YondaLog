package com.yondalog.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "memo_tags")
data class MemoTagEntity(
    @PrimaryKey val name: String,
    val createdAt: Long,
    val updatedAt: Long
)

val DefaultMemoTags = listOf("引用", "感想", "嫌いな点")
