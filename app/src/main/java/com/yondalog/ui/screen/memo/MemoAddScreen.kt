package com.yondalog.ui.screen.memo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun MemoAddScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: MemoAddViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    MemoFormScreen(
        title = "メモ追加",
        uiState = uiState,
        onBack = onBack,
        onBodyChange = viewModel::updateBody,
        onSelectTag = viewModel::selectTag,
        onToggleBook = viewModel::toggleBookSelection,
        onSave = { viewModel.save(onSaved) },
        selectionMode = BookSelectionMode.DIALOG
    )
}
