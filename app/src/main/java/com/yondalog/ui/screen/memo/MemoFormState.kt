package com.yondalog.ui.screen.memo

import com.yondalog.data.model.BookEntity

data class MemoFormState(
    val body: String = "",
    val availableBooks: List<BookEntity> = emptyList(),
    val selectedBookIds: Set<String> = emptySet(),
    val error: String? = null,
    val isSaving: Boolean = false
)
