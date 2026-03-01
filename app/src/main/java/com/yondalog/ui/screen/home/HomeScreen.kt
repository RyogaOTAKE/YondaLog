package com.yondalog.ui.screen.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yondalog.R
import com.yondalog.data.model.BookStatus
import com.yondalog.data.model.label
import com.yondalog.ui.screen.common.BottomNavBar
import com.yondalog.ui.screen.common.BottomTab
import java.util.concurrent.TimeUnit
import kotlin.math.max

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeScreen(
    uiState: HomeUiState,
    onQueryChange: (String) -> Unit,
    onStatusChange: (BookStatus?) -> Unit,
    onBookClick: (String) -> Unit,
    onAddBook: () -> Unit,
    onQuickStatusChange: (bookId: String, status: BookStatus) -> Unit,
    onQuickAddMemo: (bookId: String) -> Unit,
    onMemoList: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onClearRelated: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddBook) {
                Icon(Icons.Default.Add, contentDescription = "Add Book")
            }
        },
        bottomBar = {
            BottomNavBar(
                selected = BottomTab.BOOKS,
                onBooks = { /* already here */ },
                onMemos = onMemoList,
                onStats = onStats,
                onSettings = onSettings
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("タイトル/著者で検索") }
            )
            Spacer(modifier = Modifier.height(12.dp))
            StatusChips(
                selected = uiState.status,
                onSelected = onStatusChange
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (uiState.relatedBookIds != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("関連本のみ表示中", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onClearRelated) {
                        Text("すべて表示")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (uiState.books.isEmpty()) {
                Text("本がまだありません。右下の + から追加してください。")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(uiState.books, key = { it.book.id }) { card ->
                        val statusMenuExpanded = remember { mutableStateOf(false) }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBookClick(card.book.id) }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(card.book.title, style = MaterialTheme.typography.titleLarge)
                                        if (!card.book.author.isNullOrBlank()) {
                                            Text(card.book.author ?: "", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    IconButton(onClick = { onQuickAddMemo(card.book.id) }) {
                                        Icon(Icons.Default.Add, contentDescription = "メモ追加")
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AssistChip(
                                        onClick = { statusMenuExpanded.value = true },
                                        label = { Text(card.book.status.label()) },
                                        colors = AssistChipDefaults.assistChipColors()
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Notes,
                                            contentDescription = "メモ件数",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = card.memoCount.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (card.book.status == BookStatus.UNREAD) {
                                    val days = tsundokuDays(card.book.createdAt)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "積読 ${days}日",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                DropdownMenu(
                                    expanded = statusMenuExpanded.value,
                                    onDismissRequest = { statusMenuExpanded.value = false }
                                ) {
                                    BookStatus.values().forEach { status ->
                                        DropdownMenuItem(
                                            text = { Text(status.label()) },
                                            onClick = {
                                                statusMenuExpanded.value = false
                                                onQuickStatusChange(card.book.id, status)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tsundokuDays(createdAt: Long): Long {
    val diff = max(0L, System.currentTimeMillis() - createdAt)
    return TimeUnit.MILLISECONDS.toDays(diff)
}

@Composable
private fun StatusChips(
    selected: BookStatus?,
    onSelected: (BookStatus?) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(
            onClick = { onSelected(null) },
            label = { Text("すべて") },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (selected == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            )
        )
        BookStatus.values().forEach { status ->
            AssistChip(
                onClick = { onSelected(status) },
                label = { Text(status.label()) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (selected == status) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}
