package com.qawmierp.apk.core.storage

/**
 * Offline-queue decision rules shared by attendance/hifz/kitab sync.
 * Only a transport failure (no HTTP response) may be queued; a server
 * rejection is surfaced to the user, never queued. Permanent 4xx
 * (validation/scope) can never succeed on retry and is dropped;
 * auth/rate-limit and 5xx/network stay retryable (bounded by workers).
 */
object QueuePolicy {
    fun shouldQueue(isNetworkError: Boolean): Boolean = isNetworkError

    fun isPermanentFailure(httpCode: Int?): Boolean =
        httpCode != null && httpCode in 400..499 && httpCode !in setOf(401, 408, 429)

    const val MAX_ATTEMPTS = 5
}
