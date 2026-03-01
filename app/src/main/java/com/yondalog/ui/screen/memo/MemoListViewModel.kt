package com.yondalog.ui.screen.memo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.model.MemoWithBooks
import com.yondalog.domain.ReadingLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MemoListViewModel @Inject constructor(
    private val repository: ReadingLogRepository
) : ViewModel() {
    private val query = MutableStateFlow("")

    val items: StateFlow<List<MemoWithBooks>> = query
        .flatMapLatest { q ->
            flow {
                if (q.isBlank()) {
                    emit(repository.getAllMemosWithBooks())
                } else {
                    emit(repository.searchMemos(q, null))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val queryState: StateFlow<String> = query
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    fun updateQuery(value: String) {
        query.value = value
    }
}
