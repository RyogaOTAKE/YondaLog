package com.yondalog.data.sync

import android.content.Context
import android.net.Uri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yondalog.data.model.BackupJson
import com.yondalog.domain.ReadingLogRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException

@HiltWorker
class DriveSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: ReadingLogRepository,
    private val settingsStore: SyncSettingsStore,
    private val json: Json
) : CoroutineWorker(appContext, params) {
    private val merger = SyncMerger()

    override suspend fun doWork(): Result {
        val settings = settingsStore.get()
        if (!settings.syncEnabled || settings.syncUri.isNullOrBlank()) {
            return Result.success()
        }

        val uri = Uri.parse(settings.syncUri)
        return try {
            val now = System.currentTimeMillis()
            val remoteText = readRemoteText(uri)
            if (remoteText.isNullOrBlank()) {
                if (settings.needsInitialImport || settings.dirty) {
                    val localBackup = repository.exportBackup()
                    writeRemoteBackup(uri, localBackup)
                    settingsStore.markSynced(now)
                } else {
                    settingsStore.markSynced(now)
                }
                Result.success()
            } else {
                val remoteBackup = json.decodeFromString(BackupJson.serializer(), remoteText)
                if (settings.needsInitialImport) {
                    repository.importBackup(remoteBackup)
                    settingsStore.markSynced(now)
                    return Result.success()
                }

                val localBackup = repository.exportBackup()
                val result = merger.merge(localBackup, remoteBackup)
                if (result.needsLocalUpdate) {
                    repository.importBackup(result.merged)
                }
                if (result.needsRemoteUpdate) {
                    writeRemoteBackup(uri, result.merged)
                }
                settingsStore.markSynced(now)
                Result.success()
            }
        } catch (e: Exception) {
            settingsStore.setError(e.message ?: "同期に失敗しました")
            if (e is IOException) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    private suspend fun readRemoteText(uri: Uri): String? = withContext(Dispatchers.IO) {
        applicationContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }

    private suspend fun writeRemoteBackup(uri: Uri, backup: BackupJson) = withContext(Dispatchers.IO) {
        val text = json.encodeToString(BackupJson.serializer(), backup)
        val stream = applicationContext.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("ファイルに書き込めませんでした")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }
}
