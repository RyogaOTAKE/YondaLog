package com.yondalog.ui.screen.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.model.BookCard
import com.yondalog.data.model.BookStatus
import com.yondalog.domain.ReadingLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ReadingLogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val status = MutableStateFlow<BookStatus?>(null)
    private val relatedBookIds = MutableStateFlow<List<String>?>(null)

    init {
        val relatedMemoId: String? = savedStateHandle["relatedMemoId"]
        if (!relatedMemoId.isNullOrBlank()) {
            viewModelScope.launch {
                relatedBookIds.value = repository.getBookIdsForMemo(relatedMemoId)
            }
        }
    }

    private val bookCards = combine(query, status, relatedBookIds) { q, s, ids -> Triple(q, s, ids) }
        .flatMapLatest { (q, s, ids) ->
            if (ids != null && ids.isEmpty()) {
                flow { emit(emptyList()) }
            } else {
                repository.getBookCards(q, s, ids)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<HomeUiState> = combine(query, status, bookCards, relatedBookIds) { q, s, books, ids ->
        HomeUiState(query = q, status = s, books = books, relatedBookIds = ids)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun updateQuery(value: String) {
        query.value = value
    }

    fun updateStatus(value: BookStatus?) {
        status.value = value
    }

    fun updateBookStatus(bookId: String, status: BookStatus) {
        viewModelScope.launch {
            val book = repository.getBook(bookId).firstOrNull() ?: return@launch
            val updated = book.copy(status = status)
            repository.updateBook(updated)
        }
    }

    fun clearRelatedFilter() {
        relatedBookIds.value = null
    }
}

data class HomeUiState(
    val query: String = "",
    val status: BookStatus? = null,
    val books: List<BookCard> = emptyList(),
    val relatedBookIds: List<String>? = null
)
