package com.yondalog.ui.screen.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yondalog.ui.screen.common.BottomNavBar
import com.yondalog.ui.screen.common.BottomTab
import java.text.DateFormat
import java.util.Date

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun BackupScreen(
    onBooks: () -> Unit,
    onMemos: () -> Unit,
    onStats: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val message by viewModel.message.collectAsState()
    val syncUiState by viewModel.syncUiState.collectAsState()
    val tagSettingsUiState by viewModel.tagSettingsUiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.export(context.contentResolver, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.import(context.contentResolver, uri)
        }
    }

    val kindleImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importKindle(context.contentResolver, uri)
        }
    }

    val syncOpenLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.setSyncFile(context.contentResolver, uri)
        }
    }

    val syncCreateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.setSyncFile(context.contentResolver, uri)
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("設定") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        bottomBar = {
            BottomNavBar(
                selected = BottomTab.SETTINGS,
                onBooks = onBooks,
                onMemos = onMemos,
                onStats = onStats,
                onSettings = { /* already here */ }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "JSONでエクスポート/インポートします",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { exportLauncher.launch("yondalog_backup.json") }) {
                Text("エクスポート")
            }
            Button(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
                Text("インポート")
            }

            HorizontalDivider()

            Text(
                "Kindleライブラリからインポート",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "Kindle の JSON ファイルから本を一括インポートします（既存の本は保持されます）",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { kindleImportLauncher.launch(arrayOf("application/json")) }) {
                Text("Kindleからインポート")
            }

            HorizontalDivider()

            Text(
                "シリーズ統合",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "「進撃の巨人 1」「進撃の巨人 2」のような巻数付きの本を1シリーズにまとめます",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { viewModel.mergeSeries() }) {
                Text("シリーズを統合する")
            }

            HorizontalDivider()

            Text(
                "メモタグ",
                style = MaterialTheme.typography.titleMedium
            )
            if (tagSettingsUiState.tags.isEmpty()) {
                Text("タグがありません", style = MaterialTheme.typography.bodyMedium)
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tagSettingsUiState.tags.forEach { tag ->
                        AssistChip(onClick = {}, label = { Text(tag) })
                    }
                }
            }
            OutlinedTextField(
                value = tagSettingsUiState.newTagName,
                onValueChange = viewModel::updateNewTagName,
                label = { Text("新規タグ") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { viewModel.addTag() },
                enabled = tagSettingsUiState.newTagName.trim().isNotBlank()
            ) {
                Text("タグを追加")
            }

            HorizontalDivider()

            Text(
                "クラウド同期 (Google Drive)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "同期先: ${syncUiState.displayName ?: "未設定"}",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = { syncOpenLauncher.launch(arrayOf("application/json")) }) {
                    Text("同期先を選択/変更")
                }
                Button(onClick = { syncCreateLauncher.launch("yondalog_sync.json") }) {
                    Text("新規作成")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("自動同期", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = syncUiState.enabled,
                    onCheckedChange = { viewModel.setSyncEnabled(it) },
                    enabled = syncUiState.hasFile
                )
            }
            Button(
                onClick = { viewModel.syncNow() },
                enabled = syncUiState.hasFile && syncUiState.enabled
            ) {
                Text("今すぐ同期")
            }
            Text(
                "最終同期: ${formatDateTime(syncUiState.lastSyncAt)}",
                style = MaterialTheme.typography.bodySmall
            )
            if (!syncUiState.lastError.isNullOrBlank()) {
                Text(
                    "エラー: ${syncUiState.lastError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun formatDateTime(timestamp: Long?): String {
    return if (timestamp == null || timestamp == 0L) {
        "未同期"
    } else {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))
    }
}
