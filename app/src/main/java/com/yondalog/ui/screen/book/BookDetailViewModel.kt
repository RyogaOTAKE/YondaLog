package com.yondalog.ui.screen.book

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.MemoWithBooks
import com.yondalog.domain.ReadingLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookDetailViewModel @Inject constructor(
    private val repository: ReadingLogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val bookId: String = checkNotNull(savedStateHandle["bookId"])

    val uiState: StateFlow<BookDetailUiState> = combine(
        repository.getBook(bookId),
        repository.getMemosForBook(bookId)
    ) { book, memos ->
        BookDetailUiState(book = book, memos = memos)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookDetailUiState())

    fun deleteBook(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteBookWithPolicy(bookId)
            onComplete()
        }
    }
}

data class BookDetailUiState(
    val book: BookEntity? = null,
    val memos: List<MemoWithBooks> = emptyList()
)
