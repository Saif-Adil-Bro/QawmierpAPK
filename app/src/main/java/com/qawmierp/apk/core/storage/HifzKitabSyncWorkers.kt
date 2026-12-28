package com.qawmierp.apk.core.storage

import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.R
import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.CreateKitabLogRequest
import com.qawmierp.apk.core.network.dto.HifzPortalSubmitRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.serialization.json.Json

/**
 * Drains the pending_hifz queue through POST portal/teacher.
 * Permanent 4xx entries are dropped and the failure is recorded in
 * SessionManager so the UI can surface it; retryable failures use
 * bounded WorkManager backoff (never an endless loop).
 */
@HiltWorker
class HifzSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val pendingDao: PendingHifzDao,
    private val apiService: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val pendingItems = pendingDao.getAll()
        if (pendingItems.isEmpty()) return Result.success()

        var retryNeeded = false
        for (item in pendingItems) {
            val request = runCatching {
                json.decodeFromString(HifzPortalSubmitRequest.serializer(), item.payloadJson)
            }.getOrNull()
            if (request == null) {
                pendingDao.deleteById(item.id)
                continue
            }
            val response = runCatching { apiService.submitTeacherHifz(request) }.getOrNull()
            when {
                response != null && response.isSuccessful && response.body()?.success == true ->
                    pendingDao.deleteById(item.id)
                response != null && QueuePolicy.isPermanentFailure(response.code()) -> {
                    pendingDao.deleteById(item.id)
                    sessionManager.setLastSyncError(
                        AppStrings.get(R.string.core_hifz_sync_rejected, response.code())
                    )
                }
                else -> retryNeeded = true
            }
        }
        if (!retryNeeded) return Result.success()
        return if (runAttemptCount >= QueuePolicy.MAX_ATTEMPTS) Result.failure()
        else Result.retry()
    }
}

/** Drains the pending_kitab queue through the teacher-scoped kitab endpoint. */
@HiltWorker
class KitabSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val pendingDao: PendingKitabDao,
    private val apiService: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val pendingItems = pendingDao.getAll()
        if (pendingItems.isEmpty()) return Result.success()

        var retryNeeded = false
        for (item in pendingItems) {
            val request = runCatching {
                json.decodeFromString(CreateKitabLogRequest.serializer(), item.payloadJson)
            }.getOrNull()
            if (request == null) {
                pendingDao.deleteById(item.id)
                continue
            }
            val response = runCatching { apiService.createKitabLog(request) }.getOrNull()
            when {
                response != null && response.isSuccessful && response.body()?.success == true ->
                    pendingDao.deleteById(item.id)
                response != null && QueuePolicy.isPermanentFailure(response.code()) -> {
                    pendingDao.deleteById(item.id)
                    sessionManager.setLastSyncError(
                        AppStrings.get(R.string.core_kitab_sync_rejected, response.code())
                    )
                }
                else -> retryNeeded = true
            }
        }
        if (!retryNeeded) return Result.success()
        return if (runAttemptCount >= QueuePolicy.MAX_ATTEMPTS) Result.failure()
        else Result.retry()
    }
}
