package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable

// Batch B (FCM push): POST /api/mobile/push-tokens contract, matched to
// web app/api/mobile/push-tokens/route.ts. Identity (user/madrasa) is
// server-derived from the Bearer JWT; the app only sends the device token.
// There is no DELETE route yet, so logout clears the token locally only.
@Serializable
data class PushTokenRequest(
    val token: String,
    val platform: String = "android",
    val deviceId: String? = null,
    val deviceName: String? = null,
    val studentId: String? = null
)

@Serializable
data class PushTokenDataDto(
    val id: String? = null,
    val platform: String? = null,
    val is_active: Boolean? = null,
    val last_seen_at: String? = null
)
