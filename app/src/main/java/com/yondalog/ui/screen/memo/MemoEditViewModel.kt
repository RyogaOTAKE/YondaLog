package com.yondalog.ui.screen.memo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.domain.ReadingLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MemoEditViewModel @Inject constructor(
    private val repository: ReadingLogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val memoId: String = checkNotNull(savedStateHandle["memoId"])

    private val _uiState = MutableStateFlow(MemoFormState())
    val uiState: StateFlow<MemoFormState> = _uiState

    init {
        viewModelScope.launch {
            val books = repository.getAllBooksOnce()
            val tags = repository.getMemoTagsOnce()
            val memoWithBooks = repository.getMemoWithBooks(memoId)
            _uiState.update {
                it.copy(
                    availableBooks = books,
                    availableTags = tags,
                    selectedBookIds = memoWithBooks?.books?.map { book -> book.id }?.toSet() ?: emptySet(),
                    selectedTagName = memoWithBooks?.memo?.tagName,
                    body = memoWithBooks?.memo?.body.orEmpty()
                )
            }
        }
    }

    fun updateBody(value: String) = update { it.copy(body = value) }

    fun selectTag(tagName: String?) = update { it.copy(selectedTagName = tagName) }

    fun toggleBookSelection(bookId: String) {
        update { state ->
            val updated = state.selectedBookIds.toMutableSet()
            if (updated.contains(bookId)) {
                updated.remove(bookId)
            } else {
                updated.add(bookId)
            }
            state.copy(selectedBookIds = updated)
        }
    }

    fun save(onSaved: () -> Unit) {
        val current = _uiState.value
        if (current.body.isBlank()) {
            update { it.copy(error = "メモを入力してください") }
            return
        }
        if (current.selectedBookIds.isEmpty()) {
            update { it.copy(error = "関連本を1冊以上選択してください") }
            return
        }
        update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            repository.updateMemo(memoId, current.body.trim(), current.selectedBookIds.toList(), current.selectedTagName)
            update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteMemo(memoId)
            onDeleted()
        }
    }

    private fun update(block: (MemoFormState) -> MemoFormState) {
        _uiState.update(block)
    }
}
