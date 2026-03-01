package com.yondalog.ui.screen.book

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.metadata.BookMetadataService
import com.yondalog.data.model.BookStatus
import com.yondalog.domain.ReadingLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookAddViewModel @Inject constructor(
    private val repository: ReadingLogRepository,
    private val metadataService: BookMetadataService
) : ViewModel() {
    private val _uiState = MutableStateFlow(BookFormState())
    val uiState: StateFlow<BookFormState> = _uiState

    fun updateTitle(value: String) = update { it.copy(title = value) }
    fun updateAuthor(value: String) = update { it.copy(author = value) }
    fun updatePublishedYear(value: String) = update { it.copy(publishedYear = value.filter { ch -> ch.isDigit() }.take(4)) }
    fun updateSourceUrl(value: String) = update { it.copy(sourceUrl = value) }
    fun updateIsbn(value: String) = update { it.copy(isbn = value) }
    fun updateAsin(value: String) = update { it.copy(asin = value) }
    fun updateStatus(value: BookStatus) = update { it.copy(status = value) }

    fun setInitialSourceUrlAndFetch(value: String?) {
        if (!value.isNullOrBlank() && _uiState.value.sourceUrl.isBlank()) {
            update { it.copy(sourceUrl = value) }
            fetchMetadata()
        }
    }

    fun fetchMetadata() {
        val current = _uiState.value
        if (current.isbn.isBlank() && current.asin.isBlank() && current.sourceUrl.isBlank()) {
            update { it.copy(metadataMessage = "ISBN/ASIN/共有URLを入力してください") }
            return
        }
        update { it.copy(isFetchingMetadata = true, metadataMessage = null) }
        viewModelScope.launch {
            val metadata = when {
                current.isbn.isNotBlank() -> metadataService.fetchFromIsbn(current.isbn)
                current.asin.isNotBlank() -> metadataService.fetchFromAsin(current.asin)
                else -> metadataService.fetchFromUrlOrText(current.sourceUrl)
            }
            if (metadata != null) {
                update { state ->
                    state.copy(
                        title = if (state.title.isBlank() && !metadata.title.isNullOrBlank()) metadata.title else state.title,
                        author = if (state.author.isBlank() && !metadata.author.isNullOrBlank()) metadata.author else state.author,
                        publishedYear = if (state.publishedYear.isBlank() && metadata.publishedYear != null) metadata.publishedYear.toString() else state.publishedYear,
                        isbn = if (state.isbn.isBlank() && !metadata.isbn.isNullOrBlank()) metadata.isbn else state.isbn,
                        asin = if (state.asin.isBlank() && !metadata.asin.isNullOrBlank()) metadata.asin else state.asin,
                        isFetchingMetadata = false,
                        metadataMessage = "情報を取得しました"
                    )
                }
            } else {
                update { it.copy(isFetchingMetadata = false, metadataMessage = "情報を取得できませんでした") }
            }
        }
    }

    fun save(onSaved: (String) -> Unit) {
        val current = _uiState.value
        if (current.title.isBlank()) {
            update { it.copy(error = "タイトルを入力してください") }
            return
        }
        update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val id = repository.addBook(
                title = current.title.trim(),
                author = current.author.trim(),
                publishedYear = current.publishedYear.toIntOrNull(),
                sourceUrl = current.sourceUrl.trim(),
                isbn = current.isbn.trim(),
                asin = current.asin.trim(),
                status = current.status
            )
            update { it.copy(isSaving = false) }
            onSaved(id)
        }
    }

    private fun update(block: (BookFormState) -> BookFormState) {
        _uiState.update(block)
    }
}
