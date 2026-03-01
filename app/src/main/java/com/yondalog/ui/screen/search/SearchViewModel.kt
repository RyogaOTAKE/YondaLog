package com.yondalog.ui.screen.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.MemoWithBooks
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
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: ReadingLogRepository
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val selectedBookId = MutableStateFlow<String?>(null)

    val books: StateFlow<List<BookEntity>> = repository.getAllBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val results: StateFlow<List<MemoWithBooks>> = combine(query, selectedBookId) { q, id -> q to id }
        .flatMapLatest { (q, id) ->
            flow { emit(repository.searchMemos(q, id)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<SearchUiState> = combine(query, selectedBookId, results) { q, id, results ->
        SearchUiState(query = q, selectedBookId = id, results = results)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun updateQuery(value: String) {
        query.value = value
    }

    fun updateSelectedBookId(value: String?) {
        selectedBookId.value = value
    }
}

data class SearchUiState(
    val query: String = "",
    val selectedBookId: String? = null,
    val results: List<MemoWithBooks> = emptyList()
)
