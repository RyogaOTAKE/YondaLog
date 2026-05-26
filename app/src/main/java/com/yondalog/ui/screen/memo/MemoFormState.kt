package com.yondalog.ui.screen.memo

import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.MemoTagEntity

data class MemoFormState(
    val body: String = "",
    val availableBooks: List<BookEntity> = emptyList(),
    val availableTags: List<MemoTagEntity> = emptyList(),
    val selectedBookIds: Set<String> = emptySet(),
    val selectedTagName: String? = null,
    val error: String? = null,
    val isSaving: Boolean = false
)
