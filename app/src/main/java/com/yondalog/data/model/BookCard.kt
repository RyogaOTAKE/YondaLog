package com.yondalog.data.model

import androidx.room.Embedded

data class BookCard(
    @Embedded val book: BookEntity,
    val memoCount: Int,
    val latestMemoSnippet: String?
)
