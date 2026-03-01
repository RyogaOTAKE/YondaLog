package com.yondalog.ui.screen.book

import com.yondalog.data.model.BookStatus

data class BookFormState(
    val title: String = "",
    val author: String = "",
    val publishedYear: String = "",
    val sourceUrl: String = "",
    val isbn: String = "",
    val asin: String = "",
    val status: BookStatus = BookStatus.UNREAD,
    val isSaving: Boolean = false,
    val error: String? = null,
    val isFetchingMetadata: Boolean = false,
    val metadataMessage: String? = null
)
