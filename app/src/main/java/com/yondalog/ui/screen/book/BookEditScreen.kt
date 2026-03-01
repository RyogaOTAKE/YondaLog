package com.yondalog.ui.screen.book

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun BookEditScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: BookEditViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    BookFormScreen(
        title = "本を編集",
        uiState = uiState,
        onBack = onBack,
        onTitleChange = viewModel::updateTitle,
        onAuthorChange = viewModel::updateAuthor,
        onPublishedYearChange = viewModel::updatePublishedYear,
        onSourceUrlChange = viewModel::updateSourceUrl,
        onIsbnChange = viewModel::updateIsbn,
        onAsinChange = viewModel::updateAsin,
        onStatusChange = viewModel::updateStatus,
        onSave = { viewModel.save(onSaved) },
        onFetchMetadata = viewModel::fetchMetadata
    )
}
