package com.yondalog.ui.screen.memo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun MemoEditScreen(
    memoId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
    onShowRelatedBooks: () -> Unit,
    viewModel: MemoEditViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isEditing = rememberSaveable { mutableStateOf(false) }
    val showSelectionDialogOnEnter = rememberSaveable { mutableStateOf(false) }

    if (isEditing.value) {
        MemoFormScreen(
            title = "メモ編集",
            uiState = uiState,
            onBack = onBack,
            onBodyChange = viewModel::updateBody,
            onSelectTag = viewModel::selectTag,
            onToggleBook = viewModel::toggleBookSelection,
            onSave = { viewModel.save(onSaved) },
            onDelete = { viewModel.delete(onDeleted) },
            selectionMode = BookSelectionMode.DIALOG,
            onShowRelatedBooks = onShowRelatedBooks,
            initialShowSelectionDialog = showSelectionDialogOnEnter.value,
            onSelectionDialogConsumed = { showSelectionDialogOnEnter.value = false }
        )
    } else {
        MemoReadOnlyScreen(
            title = "メモ",
            body = uiState.body,
            tagName = uiState.selectedTagName,
            onBack = onBack,
            onEnterEdit = { isEditing.value = true },
            onDelete = { viewModel.delete(onDeleted) },
            onShowRelatedBooks = onShowRelatedBooks,
            onRequestAddRelatedBooks = {
                showSelectionDialogOnEnter.value = true
                isEditing.value = true
            }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun MemoReadOnlyScreen(
    title: String,
    body: String,
    tagName: String?,
    onBack: () -> Unit,
    onEnterEdit: () -> Unit,
    onDelete: () -> Unit,
    onShowRelatedBooks: () -> Unit,
    onRequestAddRelatedBooks: () -> Unit
) {
    val scrollState = rememberScrollState()
    val menuExpanded = remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded.value = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = menuExpanded.value,
                        onDismissRequest = { menuExpanded.value = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("関連本を表示") },
                            onClick = {
                                menuExpanded.value = false
                                onShowRelatedBooks()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("関連本の追加") },
                            onClick = {
                                menuExpanded.value = false
                                onRequestAddRelatedBooks()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("削除") },
                            onClick = {
                                menuExpanded.value = false
                                onDelete()
                            }
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(scrollState)
                .clickable { onEnterEdit() }
        ) {
            if (!tagName.isNullOrBlank()) {
                Text(
                    text = tagName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                if (body.isBlank()) "読み込み中..." else body,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
