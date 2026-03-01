package com.yondalog.data.sync

import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveSyncManager @Inject constructor(
    private val workManager: WorkManager
) {
    fun enqueueStartup() {
        enqueue("startup", ExistingWorkPolicy.KEEP, 0)
    }

    fun enqueueForLocalChange() {
        enqueue("local_change", ExistingWorkPolicy.REPLACE, 10)
    }

    fun enqueueManual() {
        enqueue("manual", ExistingWorkPolicy.REPLACE, 0)
    }

    private fun enqueue(reason: String, policy: ExistingWorkPolicy, delaySeconds: Long) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<DriveSyncWorker>()
            .setConstraints(constraints)
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .setInputData(workDataOf("reason" to reason))
            .addTag(WORK_TAG)
            .build()

        workManager.enqueueUniqueWork(UNIQUE_WORK_NAME, policy, request)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "drive_sync"
        const val WORK_TAG = "drive_sync"
    }
}
