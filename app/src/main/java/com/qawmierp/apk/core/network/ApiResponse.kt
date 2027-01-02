package com.qawmierp.apk.core.network

import com.qawmierp.apk.core.network.dto.FlexibleBooleanSerializer
import com.qawmierp.apk.core.network.dto.FlexibleIntDefaultSerializer
import com.qawmierp.apk.core.network.dto.FlexibleIntSerializer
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
    val page: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 1,
    val limit: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 20,
    val total: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val totalPages: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 1,
    val unread_count: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    // Messaging (Batch 25B-2) cursor meta
    val nextCursor: String? = null,
    val hasMore: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null,
    val totalUnread: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val migrationPending: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null,
    val created: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null,
    val idempotent: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null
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
