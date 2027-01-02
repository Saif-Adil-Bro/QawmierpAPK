package com.qawmierp.apk.core.storage

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.BulkAttendanceRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class AttendanceSyncSummary(
    val syncedCount: Int = 0,
    val permanentFailureCount: Int = 0,
    val retryPendingCount: Int = 0,
    val lastError: String? = null
)

@Serializable
private data class SyncErrorBody(
    val message: String? = null,
    val code: String? = null
)

/**
 * Shared offline-attendance drain logic used by both [AttendanceSyncWorker]
 * and manual in-app Retry.
 *
 * Rules:
 * - Never silently drop a failed batch.
 * - Permanent 4xx rejections (scope/validation/leave-override) are removed from
 *   the retry queue so they do not loop forever, AND the server error message
 *   (or localized HTTP fallback) is persisted via [recordError] so the UI
 *   always displays it to the teacher.
 * - Corrupt payloads are removed AND recorded as an error (never silent).
 * - Transient failures (network / 5xx / 401 / 408 / 429) remain queued for
 *   retry AND record an actionable error message.
 * - When every queued item syncs cleanly with zero errors, previous sync errors
 *   are cleared.
 */
@Singleton
class AttendanceSyncCoordinator @Inject constructor(
    private val pendingDao: PendingAttendanceDao,
    private val apiService: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) {
    suspend fun syncPending(): AttendanceSyncSummary = syncPending(
        recordError = { sessionManager.setLastAttendanceSyncError(it) }
    )

    internal suspend fun syncPending(
        recordError: (String?) -> Unit
    ): AttendanceSyncSummary {
        val pendingItems = pendingDao.getAll()
        if (pendingItems.isEmpty()) {
            return AttendanceSyncSummary()
        }

        var synced = 0
        var permanentFailures = 0
        var retryPending = 0
        var lastError: String? = null

        for (item in pendingItems) {
            val request = runCatching {
                json.decodeFromString(BulkAttendanceRequest.serializer(), item.payloadJson)
            }.getOrNull()

            if (request == null) {
                pendingDao.deleteById(item.id)
                permanentFailures++
                lastError = msg(
                    R.string.core_attendance_sync_corrupt,
                    "অফলাইনে সংরক্ষিত হাজিরা ডেটা পড়া যায়নি (%1\$s)। অনুগ্রহ করে আবার হাজিরা দিন।",
                    item.date
                )
                continue
            }

            val response = runCatching { apiService.submitBulkAttendance(request) }.getOrNull()
            when {
                response != null && response.isSuccessful && response.body()?.success == true -> {
                    pendingDao.deleteById(item.id)
                    synced++
                }
                response != null && QueuePolicy.isPermanentFailure(response.code()) -> {
                    val serverMsg = extractErrorMessage(response.errorBody()?.string(), response.body()?.message)
                    pendingDao.deleteById(item.id)
                    permanentFailures++
                    lastError = serverMsg?.let {
                        msg(
                            R.string.core_attendance_sync_rejected_detail,
                            "অফলাইন হাজিরা (%1\$s) সার্ভারে গৃহীত হয়নি: %2\$s",
                            item.date, it
                        )
                    } ?: msg(
                        R.string.core_attendance_sync_rejected,
                        "অফলাইন হাজিরা (%1\$s) সার্ভারে গৃহীত হয়নি (HTTP %2\$s)।",
                        item.date, response.code().toString()
                    )
                }
                response != null -> {
                    val serverMsg = extractErrorMessage(response.errorBody()?.string(), response.body()?.message)
                    retryPending++
                    lastError = serverMsg ?: msg(
                        R.string.core_attendance_sync_retry_failed,
                        "অফলাইন হাজিরা সিঙ্ক করা যায়নি (HTTP %1\$s)। আবার চেষ্টা করুন।",
                        response.code().toString()
                    )
                }
                else -> {
                    retryPending++
                    lastError = msg(
                        R.string.core_error_network,
                        "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। সংযোগ দেখে আবার চেষ্টা করুন।"
                    )
                }
            }
        }

        if (lastError != null) {
            recordError(lastError)
        } else if (synced > 0 && pendingDao.count() == 0) {
            recordError(null)
        }

        return AttendanceSyncSummary(
            syncedCount = synced,
            permanentFailureCount = permanentFailures,
            retryPendingCount = retryPending,
            lastError = lastError
        )
    }

    private fun extractErrorMessage(errorRaw: String?, bodyMessage: String?): String? {
        bodyMessage?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        if (errorRaw.isNullOrBlank()) return null
        return runCatching {
            json.decodeFromString(SyncErrorBody.serializer(), errorRaw).message?.trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun msg(resId: Int, fallback: String, vararg args: Any?): String =
        runCatching { AppStrings.get(resId, *args) }.getOrElse {
            if (args.isEmpty()) fallback else runCatching { String.format(fallback, *args) }.getOrDefault(fallback)
        }
}

@HiltWorker
class AttendanceSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val coordinator: AttendanceSyncCoordinator,
    private val sessionManager: SessionManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val summary = coordinator.syncPending()
        if (summary.retryPendingCount == 0) return Result.success()
        if (runAttemptCount >= QueuePolicy.MAX_ATTEMPTS) {
            if (summary.lastError.isNullOrBlank()) {
                sessionManager.setLastAttendanceSyncError(
                    runCatching { AppStrings.get(R.string.core_attendance_sync_exhausted) }
                        .getOrDefault("অফলাইন হাজিরা স্বয়ংক্রিয়ভাবে সিঙ্ক হয়নি। হাজিরা পেজ থেকে আবার চেষ্টা করুন।")
                )
            }
            return Result.failure()
        }
        return Result.retry()
    }
}
