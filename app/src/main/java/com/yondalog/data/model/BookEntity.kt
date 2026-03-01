package com.yondalog.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String? = null,
    val publishedYear: Int? = null,
    val finishedAt: Long? = null,
    val sourceUrl: String? = null,
    val isbn: String? = null,
    val asin: String? = null,
    val coverUri: String? = null,
    val status: BookStatus = BookStatus.UNREAD,
    val createdAt: Long,
    val updatedAt: Long
)
