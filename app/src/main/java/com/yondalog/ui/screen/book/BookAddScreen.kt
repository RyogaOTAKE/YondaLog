package com.yondalog.ui.screen.book

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun BookAddScreen(
    initialSourceUrl: String?,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    viewModel: BookAddViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(initialSourceUrl) {
        viewModel.setInitialSourceUrlAndFetch(initialSourceUrl)
    }

    BookFormScreen(
        title = "本を追加",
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
        onFetchMetadata = viewModel::fetchMetadata,
        initialSourceUrl = initialSourceUrl
    )
}
