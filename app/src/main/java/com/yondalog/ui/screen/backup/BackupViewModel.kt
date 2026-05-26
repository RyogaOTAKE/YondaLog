package com.yondalog.ui.screen.backup

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.model.BackupJson
import com.yondalog.data.model.KindleItem
import com.yondalog.data.sync.DriveSyncManager
import com.yondalog.data.sync.SyncSettings
import com.yondalog.data.sync.SyncSettingsStore
import com.yondalog.domain.ReadingLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class SyncUiState(
    val enabled: Boolean = false,
    val displayName: String? = null,
    val lastSyncAt: Long? = null,
    val lastError: String? = null,
    val hasFile: Boolean = false
)

data class TagSettingsUiState(
    val tags: List<String> = emptyList(),
    val newTagName: String = ""
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: ReadingLogRepository,
    private val syncSettingsStore: SyncSettingsStore,
    private val syncManager: DriveSyncManager
) : ViewModel() {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _syncUiState = MutableStateFlow(SyncUiState())
    val syncUiState: StateFlow<SyncUiState> = _syncUiState

    private val _tagSettingsUiState = MutableStateFlow(TagSettingsUiState())
    val tagSettingsUiState: StateFlow<TagSettingsUiState> = _tagSettingsUiState

    init {
        viewModelScope.launch {
            syncSettingsStore.settingsFlow.collect { settings ->
                _syncUiState.value = settings.toUiState()
            }
        }
        viewModelScope.launch {
            repository.getMemoTags().collect { tags ->
                _tagSettingsUiState.value = _tagSettingsUiState.value.copy(tags = tags.map { it.name })
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun export(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val backup = repository.exportBackup()
                val text = json.encodeToString(BackupJson.serializer(), backup)
                val stream = contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("ファイルを開けませんでした")
                stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                _message.value = "エクスポートしました"
            }.onFailure { e ->
                _message.value = "エクスポートに失敗しました: ${e.message}"
            }
        }
    }

    fun import(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: throw IllegalStateException("ファイルを読み込めませんでした")
                val backup = json.decodeFromString(BackupJson.serializer(), text)
                repository.importBackup(backup)
                syncSettingsStore.markDirty(System.currentTimeMillis())
                syncManager.enqueueForLocalChange()
            }.onSuccess {
                _message.value = "インポートしました"
            }.onFailure { e ->
                _message.value = "インポートに失敗しました: ${e.message}"
            }
        }
    }

    fun importKindle(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: throw IllegalStateException("ファイルを読み込めませんでした")
                val items = json.decodeFromString<List<KindleItem>>(text)
                repository.importKindleBooks(items)
            }.onSuccess { added ->
                _message.value = "Kindleから${added}冊インポートしました"
            }.onFailure { e ->
                _message.value = "Kindleインポートに失敗しました: ${e.message}"
            }
        }
    }

    fun setSyncFile(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                contentResolver.takePersistableUriPermission(uri, flags)
                val displayName = queryDisplayName(contentResolver, uri)
                syncSettingsStore.setSyncFile(uri.toString(), displayName)
                syncManager.enqueueManual()
            }.onSuccess {
                _message.value = "同期先を設定しました"
            }.onFailure { e ->
                _message.value = "同期先の設定に失敗しました: ${e.message}"
            }
        }
    }

    fun setSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncSettingsStore.setSyncEnabled(enabled)
            if (enabled) {
                syncManager.enqueueManual()
            }
        }
    }

    fun syncNow() {
        syncManager.enqueueManual()
    }

    fun mergeSeries() {
        viewModelScope.launch {
            runCatching {
                repository.mergeBooksBySeries()
            }.onSuccess { count ->
                _message.value = if (count > 0) "${count}シリーズを統合しました" else "統合できるシリーズはありませんでした"
            }.onFailure { e ->
                _message.value = "シリーズ統合に失敗しました: ${e.message}"
            }
        }
    }

    fun updateNewTagName(value: String) {
        _tagSettingsUiState.value = _tagSettingsUiState.value.copy(newTagName = value)
    }

    fun addTag() {
        val name = _tagSettingsUiState.value.newTagName.trim()
        if (name.isBlank()) return
        viewModelScope.launch {
            val added = repository.addMemoTag(name)
            _tagSettingsUiState.value = _tagSettingsUiState.value.copy(newTagName = "")
            _message.value = if (added) "タグを追加しました" else "同じ名前のタグがあります"
        }
    }

    private fun queryDisplayName(contentResolver: ContentResolver, uri: Uri): String? {
        return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
    }

    private fun SyncSettings.toUiState(): SyncUiState {
        return SyncUiState(
            enabled = syncEnabled,
            displayName = syncDisplayName,
            lastSyncAt = lastSyncAt,
            lastError = lastError,
            hasFile = !syncUri.isNullOrBlank()
        )
    }
}
