package com.qawmierp.apk.core.network

import kotlinx.serialization.Serializable

@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val meta: PaginationMeta? = null,
    val message: String? = null,
    val code: String? = null
)

@Serializable
data class PaginationMeta(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val totalPages: Int = 1,
    val unread_count: Int? = null,
    // Messaging (Batch 25B-2) cursor meta
    val nextCursor: String? = null,
    val hasMore: Boolean? = null,
    val totalUnread: Int? = null,
    val migrationPending: Boolean? = null,
    val created: Boolean? = null,
    val idempotent: Boolean? = null
)

sealed class ApiResult<out T> {
    data class Success<T>(
        val data: T,
        val meta: PaginationMeta? = null,
        val message: String? = null
    ) : ApiResult<T>()

    data class Error(
        val message: String,
        val code: String? = null,
        val httpCode: Int? = null,
        /** True only for transport failures (no HTTP response) — safe to queue offline. */
        val isNetworkError: Boolean = false
    ) : ApiResult<Nothing>()
}
