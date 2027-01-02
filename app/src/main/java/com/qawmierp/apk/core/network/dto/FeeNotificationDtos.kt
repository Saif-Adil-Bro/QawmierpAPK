package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class StudentFeeDto(
    val id: String = "",
    val student_id: String? = null,
    val title: String? = null,
    val amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val paid_amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val due_date: String? = null,
    val status: String = "unpaid"
)

@Serializable
data class NotificationDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val category: String? = null,
    val title: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val message: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    // Portal-filtered rows carry description/timestamp, not message/created_at.
    val description: String? = null,
    val timestamp: String? = null,
    val severity: String? = null,
    val is_read: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = false,
    val created_at: String? = null
) {
    val displayText: String get() = message.ifBlank { description ?: "" }
    val displayTime: String? get() = timestamp ?: created_at
}

@Serializable
data class AppVersionDto(
    val min_supported_version_code: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 1,
    val latest_version_code: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 1,
    val update_url: String? = null,
    val message_bn: @Serializable(with = FlexibleStringDefaultSerializer::class) String = ""
)

@Serializable
data class MarkNotificationRequest(
    val notification_id: String? = null,
    val mark_all: Boolean? = null
)

@Serializable
data class FeeInvoiceDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val billing_period: String? = null,
    val title: String? = null,
    val fee_type: String? = null,
    val payable_amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val paid_amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val due_amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val due_date: String? = null,
    val status: String? = null
)

@Serializable
data class MarkReadResultDto(
    val updated: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = false,
    val unread_count: @Serializable(with = FlexibleIntSerializer::class) Int? = null
)
