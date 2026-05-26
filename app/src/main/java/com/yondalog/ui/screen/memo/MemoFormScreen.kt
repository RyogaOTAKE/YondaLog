package com.yondalog.ui.screen.memo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp

enum class BookSelectionMode {
    INLINE,
    DIALOG
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun MemoFormScreen(
    title: String,
    uiState: MemoFormState,
    onBack: () -> Unit,
    onBodyChange: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onToggleBook: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    selectionMode: BookSelectionMode = BookSelectionMode.INLINE,
    onShowRelatedBooks: (() -> Unit)? = null,
    initialShowSelectionDialog: Boolean = false,
    onSelectionDialogConsumed: (() -> Unit)? = null
) {
    val selectedCount = uiState.selectedBookIds.size
    val menuExpanded = remember { mutableStateOf(false) }
    val tagMenuExpanded = remember { mutableStateOf(false) }
    val showSelectionDialog = remember { mutableStateOf(false) }
    var selectionQuery by remember { mutableStateOf("") }
    val filteredAvailableBooks = uiState.availableBooks.filter { book ->
        val query = selectionQuery.trim()
        if (query.isBlank()) {
            true
        } else {
            book.title.contains(query, ignoreCase = true) ||
                (book.author?.contains(query, ignoreCase = true) == true)
        }
    }

    LaunchedEffect(initialShowSelectionDialog, selectionMode) {
        if (selectionMode == BookSelectionMode.DIALOG && initialShowSelectionDialog) {
            selectionQuery = ""
            showSelectionDialog.value = true
            onSelectionDialogConsumed?.invoke()
        }
    }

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
                    if (selectionMode == BookSelectionMode.DIALOG || onDelete != null) {
                        IconButton(onClick = { menuExpanded.value = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                        }
                        DropdownMenu(
                            expanded = menuExpanded.value,
                            onDismissRequest = { menuExpanded.value = false }
                        ) {
                            if (selectionMode == BookSelectionMode.DIALOG) {
                                DropdownMenuItem(
                                    text = { Text("関連本を表示") },
                                    onClick = {
                                        menuExpanded.value = false
                                        onShowRelatedBooks?.invoke()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("関連本の追加") },
                                    onClick = {
                                        menuExpanded.value = false
                                        selectionQuery = ""
                                        showSelectionDialog.value = true
                                    }
                                )
                            }
                            if (onDelete != null) {
                                DropdownMenuItem(
                                    text = { Text("削除") },
                                    onClick = {
                                        menuExpanded.value = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = onSave, enabled = !uiState.isSaving) {
                        Icon(Icons.Default.Check, contentDescription = "保存")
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
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.error != null) {
                Text(uiState.error, color = MaterialTheme.colorScheme.error)
            }

            val textFieldModifier = if (selectionMode == BookSelectionMode.DIALOG) {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .weight(1f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
            }

            OutlinedTextField(
                value = uiState.body,
                onValueChange = onBodyChange,
                label = { Text("メモ") },
                minLines = 6,
                maxLines = 12,
                modifier = textFieldModifier
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("タグ", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { tagMenuExpanded.value = true }) {
                    Text(uiState.selectedTagName ?: "タグなし")
                }
                DropdownMenu(
                    expanded = tagMenuExpanded.value,
                    onDismissRequest = { tagMenuExpanded.value = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("タグなし") },
                        onClick = {
                            tagMenuExpanded.value = false
                            onSelectTag(null)
                        }
                    )
                    uiState.availableTags.forEach { tag ->
                        DropdownMenuItem(
                            text = { Text(tag.name) },
                            onClick = {
                                tagMenuExpanded.value = false
                                onSelectTag(tag.name)
                            }
                        )
                    }
                }
            }

            if (selectionMode == BookSelectionMode.INLINE) {
                Text("関連本", style = MaterialTheme.typography.titleLarge)
                if (uiState.availableBooks.isEmpty()) {
                    Text("関連本がありません。先に本を追加してください。")
                } else {
                    BookSelectionList(
                        availableBooks = uiState.availableBooks,
                        selectedBookIds = uiState.selectedBookIds,
                        onToggleBook = onToggleBook,
                        selectedCount = selectedCount,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showSelectionDialog.value) {
        AlertDialog(
            onDismissRequest = {
                selectionQuery = ""
                showSelectionDialog.value = false
            },
            title = { Text("関連本の選択") },
            text = {
                if (uiState.availableBooks.isEmpty()) {
                    Text("関連本がありません。先に本を追加してください。")
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = selectionQuery,
                            onValueChange = { selectionQuery = it },
                            label = { Text("関連本を検索") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (filteredAvailableBooks.isEmpty()) {
                            Text("検索結果がありません")
                        } else {
                            BookSelectionList(
                                availableBooks = filteredAvailableBooks,
                                selectedBookIds = uiState.selectedBookIds,
                                onToggleBook = onToggleBook,
                                selectedCount = selectedCount,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    selectionQuery = ""
                    showSelectionDialog.value = false
                }) {
                    Text("閉じる")
                }
            }
        )
    }
}

@Composable
private fun BookSelectionList(
    availableBooks: List<com.yondalog.data.model.BookEntity>,
    selectedBookIds: Set<String>,
    onToggleBook: (String) -> Unit,
    selectedCount: Int,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        items(availableBooks, key = { it.id }) { book ->
            Card(modifier = Modifier.fillMaxWidth()) {
                val selected = selectedBookIds.contains(book.id)
                val canToggleOff = selectedCount > 1 || !selected
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(book.title, style = MaterialTheme.typography.bodyLarge)
                    if (!book.author.isNullOrBlank()) {
                        Text(book.author ?: "", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { if (canToggleOff) onToggleBook(book.id) },
                            enabled = canToggleOff
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (selected) "選択中" else "未選択")
                    }
                }
            }
        }
    }
}
