package com.resepharian.app.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Penjadwal sinkronisasi latar belakang ke Firestore agar tidak memblokir thread UI.
 */
interface SyncScheduler {
    fun scheduleImmediatePush()
    fun schedulePeriodicSync()
}

/**
 * Implementasi [SyncScheduler] berbasis [WorkManager] dengan constraint jaringan terhubung,
 * kebijakan unique work, dan backoff eksponensial.
 */
@Singleton
class WorkManagerSyncScheduler @Inject constructor(
    private val workManagerProvider: Provider<WorkManager>
) : SyncScheduler {

    override fun scheduleImmediatePush() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(connectedConstraints())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()
        workManagerProvider.get().enqueueUniqueWork(
            SyncWorker.ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    override fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(
            SyncWorker.PERIODIC_INTERVAL_HOURS,
            TimeUnit.HOURS
        )
            .setConstraints(connectedConstraints())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()
        workManagerProvider.get().enqueueUniquePeriodicWork(
            SyncWorker.PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun connectedConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
}

/**
 * Worker WorkManager untuk menjalankan dorongan perubahan lokal tertunda lewat [SyncManager].
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncManager: SyncManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = mapResultToWorkResult(syncManager.pushPendingChanges())

    internal fun mapResultToWorkResult(result: AppResult<SyncPushResult>): Result = when (result) {
        is AppResult.Success -> Result.success()
        is AppResult.Error -> when (result.error) {
            is AppError.Auth,
            is AppError.Validation,
            AppError.NotFound -> Result.failure()

            AppError.Network,
            AppError.Timeout,
            is AppError.Server,
            is AppError.Unknown -> Result.retry()
        }
    }

    companion object {
        const val ONE_TIME_WORK_NAME = "resep_harian_sync_push_immediate"
        const val PERIODIC_WORK_NAME = "resep_harian_sync_push_periodic"
        const val PERIODIC_INTERVAL_HOURS = 6L
    }
}
