package com.yondalog.ui.screen.book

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yondalog.data.model.BookStatus
import com.yondalog.data.model.label
import com.yondalog.ui.screen.common.BottomNavBar
import com.yondalog.ui.screen.common.BottomTab
import com.yondalog.ui.util.formatTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BookDetailScreen(
    uiState: BookDetailUiState,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: () -> Unit,
    onMemoClick: (String) -> Unit,
    onAddMemo: (String) -> Unit,
    onSearchMercari: () -> Unit,
    onSearchAmazon: () -> Unit,
    onBooks: () -> Unit,
    onMemos: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit
) {
    val book = uiState.book
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(book?.title ?: "") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (book != null) {
                        IconButton(onClick = { onEdit(book.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (book != null) {
                FloatingActionButton(onClick = { onAddMemo(book.id) }) {
                    Text("+ メモ")
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End,
        bottomBar = {
            BottomNavBar(
                selected = BottomTab.BOOKS,
                onBooks = onBooks,
                onMemos = onMemos,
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
                .padding(16.dp)
        ) {
            if (book == null) {
                Text("本が見つかりませんでした")
                return@Column
            }

            Text(book.title, style = MaterialTheme.typography.titleLarge)
            if (!book.author.isNullOrBlank()) {
                Text(book.author ?: "", style = MaterialTheme.typography.bodyMedium)
            }
            if (book.publishedYear != null) {
                Text("発行年: ${book.publishedYear}", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("ステータス: ${book.status.label()}")
            Spacer(modifier = Modifier.height(4.dp))
            Text("登録日: ${formatDateOnly(book.createdAt)}")
            Text("読了日: ${book.finishedAt?.let(::formatDateOnly) ?: "-"}")
            Spacer(modifier = Modifier.height(16.dp))

            if (book.status == BookStatus.CONSIDERING_PURCHASE) {
                Text("この本を探す", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSearchMercari,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("メルカリで探す")
                    }
                    OutlinedButton(
                        onClick = onSearchAmazon,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Amazon で探す")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("メモ", style = MaterialTheme.typography.titleLarge)
                if (book != null) {
                    TextButton(onClick = { onAddMemo(book.id) }) {
                        Text("メモ追加")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.memos.isEmpty()) {
                Text("メモがありません。+ メモから追加してください。")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(uiState.memos, key = { it.memo.id }) { memo ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMemoClick(memo.memo.id) }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                if (!memo.memo.tagName.isNullOrBlank()) {
                                    Text(
                                        text = memo.memo.tagName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(memo.memo.body, style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(formatTimestamp(memo.memo.updatedAt))
                            }
                        }
                    }
                }
            }
        }
    }
}

private val bookDateFormatter = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

private fun formatDateOnly(timestamp: Long): String {
    return bookDateFormatter.format(Date(timestamp))
}
