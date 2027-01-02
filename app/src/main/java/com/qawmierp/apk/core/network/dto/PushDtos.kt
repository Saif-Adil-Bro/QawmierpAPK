package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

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

// Push status/test (Settings screen): GET push-tokens tells how many device
// tokens the server holds for this user; POST push-tokens/test sends a test
// notification to them and reports what FCM did. Field names are camelCase
// exactly as the server sends them.
@Serializable
data class PushTokenStatusDto(
    val tokenCount: Int = 0,
    val withStudent: Int = 0,
    val fcmConfigured: Boolean = false
)

@Serializable
data class PushTestResultDto(
    val fcmConfigured: Boolean = false,
    val oauthOk: Boolean = false,
    val oauthErrorCode: String? = null,
    val tokenCount: Int = 0,
    val sent: Int = 0,
    val failed: Int = 0,
    // Element shape is server-defined (string or object); JsonElement keeps
    // parsing tolerant either way — the UI only shows the first one as text.
    val errors: List<JsonElement> = emptyList()
) {
    /** First server error as display text, or null when there is none. */
    fun firstErrorText(): String? {
        val first = errors.firstOrNull() ?: return null
        val text = if (first is JsonPrimitive && first.isString) first.content
        else first.toString()
        return text.takeIf { it.isNotBlank() }?.take(200)
    }
}
