package com.qawmierp.apk.core.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import com.google.firebase.messaging.FirebaseMessaging
import com.qawmierp.apk.R
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.PushTestResultDto
import com.qawmierp.apk.core.network.dto.PushTokenRequest
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Why the last token registration attempt failed (Settings screen shows it). */
enum class PushRegistrationFailure {
    /** FCM gave no token (no Play services, Firebase unreachable, …). */
    FCM_TOKEN_UNAVAILABLE,
    /** Server answered with an error; httpCode carries the status. */
    SERVER_ERROR,
    /** No answer at all — offline / transport failure. */
    NETWORK
}

enum class PushRegistrationState { IDLE, IN_PROGRESS, SUCCESS, FAILED }

/** Outcome of the last registration attempt, for the Settings screen. */
data class PushRegistrationStatus(
    val state: PushRegistrationState = PushRegistrationState.IDLE,
    val failure: PushRegistrationFailure? = null,
    val httpCode: Int? = null,
    /** Server error code/message or exception summary, for Settings. */
    val detail: String? = null,
    val lastAttemptAtMillis: Long? = null
)

/** What a POST push-tokens/test result means, in user terms. */
enum class PushTestOutcome {
    SENT,
    NO_TOKEN,
    FCM_NOT_CONFIGURED,
    FCM_AUTH_ERROR,
    SEND_FAILED
}

/**
 * Batch B (FCM push): notification channel, device-token registration with
 * POST /api/mobile/push-tokens, and the pending deep link a notification tap
 * leaves for AppNavGraph. All failures are fail-soft — push must never break
 * login or the portals (e.g. no Play services, server key not set yet) —
 * but they are no longer silent: [registrationStatus] remembers the last
 * attempt's outcome so Settings can show why push is not arriving.
 */
@Singleton
class PushManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionManager: SessionManager,
    private val apiService: QawmiApiService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Raw (type, screen) from a tapped notification, consumed by AppNavGraph. */
    private val _pendingDeepLink = MutableStateFlow<Pair<String?, String?>?>(null)
    val pendingDeepLink: StateFlow<Pair<String?, String?>?> = _pendingDeepLink.asStateFlow()

    fun setPendingDeepLink(type: String?, screen: String?) {
        if (type.isNullOrBlank() && screen.isNullOrBlank()) return
        _pendingDeepLink.value = type to screen
    }

    fun clearPendingDeepLink() {
        _pendingDeepLink.value = null
    }

    /** Last registration attempt's outcome; Settings renders this live. */
    private val _registrationStatus = MutableStateFlow(PushRegistrationStatus())
    val registrationStatus: StateFlow<PushRegistrationStatus> =
        _registrationStatus.asStateFlow()

    private fun setStatus(
        state: PushRegistrationState,
        failure: PushRegistrationFailure? = null,
        httpCode: Int? = null,
        detail: String? = null
    ) {
        _registrationStatus.value = PushRegistrationStatus(
            state = state,
            failure = failure,
            httpCode = httpCode,
            detail = detail?.takeIf { it.isNotBlank() }?.take(200),
            lastAttemptAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Creates the notification channel (Android 8+). The name/description come
     * from string resources in the app's chosen language (Bengali by default),
     * not the phone's system locale.
     */
    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val localized = localizedContext()
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.push_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localized.getString(R.string.push_channel_description)
            enableVibration(true)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    private fun localizedContext(): Context {
        val locale = Locale(sessionManager.getLanguage())
        val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return context.createConfigurationContext(config)
    }

    /**
     * Fetches the current FCM token and registers it for the logged-in user.
     * Called after login/register and on app start with a saved session.
     * [force] re-registers even if this user already registered this token
     * (login is the moment the server mapping must be right).
     */
    fun registerCurrentToken(force: Boolean = false) {
        ensureNotificationChannel()
        if (sessionManager.getAccessToken().isNullOrBlank()) return
        setStatus(PushRegistrationState.IN_PROGRESS)
        fetchTokenAndRegister(force, attempt = 0)
    }

    /**
     * One FCM token fetch; a failure (or blank token) retries exactly once
     * after a short delay — right after install / first app open Firebase
     * often is not ready yet, and that silent miss left production with
     * zero device tokens.
     */
    private fun fetchTokenAndRegister(force: Boolean, attempt: Int) {
        val started = runCatching {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                val token = if (task.isSuccessful) task.result else null
                if (!token.isNullOrBlank()) {
                    onTokenAvailable(token, force)
                } else {
                    onTokenFetchFailed(force, attempt)
                }
            }
        }
        if (started.isFailure) onTokenFetchFailed(force, attempt)
    }

    private fun onTokenFetchFailed(force: Boolean, attempt: Int) {
        if (attempt < MAX_TOKEN_FETCH_RETRIES) {
            scope.launch {
                delay(TOKEN_FETCH_RETRY_DELAY_MS)
                // Session may have ended while waiting; don't register then.
                if (!sessionManager.getAccessToken().isNullOrBlank()) {
                    fetchTokenAndRegister(force, attempt + 1)
                }
            }
        } else {
            setStatus(
                PushRegistrationState.FAILED,
                failure = PushRegistrationFailure.FCM_TOKEN_UNAVAILABLE
            )
        }
    }

    /** FirebaseMessagingService.onNewToken entry point. */
    fun onNewToken(token: String) {
        sessionManager.setFcmToken(token)
        // A fresh token is not registered for anyone yet.
        sessionManager.setFcmRegisteredUserId(null)
        sessionManager.setFcmRegisteredStudentId(null)
        if (!sessionManager.getAccessToken().isNullOrBlank()) {
            onTokenAvailable(token, force = true)
        }
        // Not logged in: the token is stored locally and registerCurrentToken
        // runs right after the next login.
    }

    private fun onTokenAvailable(token: String, force: Boolean) {
        sessionManager.setFcmToken(token)
        val userId = sessionManager.getUser()?.id
        val studentId = sessionManager.getSelectedStudentId()
        if (!shouldRegister(
                force = force,
                userId = userId,
                registeredUserId = sessionManager.getFcmRegisteredUserId(),
                studentId = studentId,
                registeredStudentId = sessionManager.getFcmRegisteredStudentId()
            )
        ) {
            // Already registered for this exact (user, student) — that is a
            // success state, not "unknown", for the Settings screen.
            setStatus(PushRegistrationState.SUCCESS)
            return
        }
        setStatus(PushRegistrationState.IN_PROGRESS)
        scope.launch {
            // Only a UUID-shaped selected student may be sent: the server
            // column is UUID/FK, and a human student code (AHM-480001)
            // left in the session made registration fail outright.
            val linkStudentId = studentId?.takeIf { UUID_REGEX.matches(it) }
            var lastFailure: PushRegistrationStatus? = null
            // One retry: a deploy-window HTML 500 or a transient transport
            // error must not leave the device unregistered until next login.
            repeat(2) { attempt ->
                try {
                    val response = apiService.registerPushToken(
                        PushTokenRequest(
                            token = token,
                            platform = "android",
                            deviceId = deviceId(),
                            deviceName = deviceName(),
                            studentId = linkStudentId
                        )
                    )
                    val rawBody = runCatching { response.body()?.use { it.string() } }.getOrNull()
                    if (response.isSuccessful && !isExplicitFailureBody(rawBody)) {
                        if (userId != null) {
                            sessionManager.setFcmRegisteredUserId(userId)
                            sessionManager.setFcmRegisteredStudentId(studentId)
                        }
                        setStatus(PushRegistrationState.SUCCESS)
                        return@launch
                    }
                    val errBody = if (response.isSuccessful) {
                        rawBody
                    } else {
                        runCatching { response.errorBody()?.use { it.string() } }.getOrNull()
                    }
                    lastFailure = PushRegistrationStatus(
                        state = PushRegistrationState.FAILED,
                        failure = PushRegistrationFailure.SERVER_ERROR,
                        httpCode = response.code(),
                        detail = serverErrorDetail(errBody)
                    )
                } catch (e: Exception) {
                    lastFailure = PushRegistrationStatus(
                        state = PushRegistrationState.FAILED,
                        failure = registrationFailureFor(e),
                        detail = "${e.javaClass.simpleName}: ${e.message.orEmpty()}"
                            .take(200)
                    )
                }
                if (attempt == 0) delay(2_000)
            }
            lastFailure?.let {
                setStatus(it.state, it.failure, it.httpCode, it.detail)
            }
            // Fail-soft: a failed registration retries on next login/app
            // start/portal load because the markers stay stale.
        }
    }

    /**
     * Logout: the server has no token-removal route yet (POST only), so clear
     * locally and delete the FCM token itself — the old token stops working
     * and the next login gets a fresh one to register. Residual: the stale
     * server row remains until a DELETE /push-tokens route exists; sends to
     * the deleted token fail at FCM and should be pruned server-side.
     */
    fun onLogout() {
        sessionManager.setFcmToken(null)
        sessionManager.setFcmRegisteredUserId(null)
        sessionManager.setFcmRegisteredStudentId(null)
        _registrationStatus.value = PushRegistrationStatus()
        clearPendingDeepLink()
        runCatching { FirebaseMessaging.getInstance().deleteToken() }
    }

    private fun deviceId(): String? = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun deviceName(): String =
        listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { !it.isNullOrBlank() }
            .joinToString(" ")
            .trim()
            .ifBlank { "Android" }

    companion object {
        const val CHANNEL_ID = "qawmierp_general"

        val UUID_REGEX = Regex(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-" +
                "[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
        )

        /** True only when an HTTP 2xx body explicitly reports `"success": false`. */
        fun isExplicitFailureBody(body: String?): Boolean {
            if (body.isNullOrBlank()) return false
            return Regex("\"success\"\\s*:\\s*false\\b").containsMatchIn(body)
        }

        /**
         * "DB_ERROR: invalid input syntax…" from the server's JSON error
         * body, so Settings shows the real cause instead of "server error".
         * Non-JSON bodies (deploy-window HTML) yield a short raw excerpt.
         */
        fun serverErrorDetail(errorBody: String?): String? {
            val body = errorBody?.trim().orEmpty()
            if (body.isEmpty()) return null
            val code = Regex("\"code\"\\s*:\\s*\"([^\"]+)\"")
                .find(body)?.groupValues?.get(1)
            val pgCode = Regex("\"pgCode\"\\s*:\\s*\"([^\"]+)\"")
                .find(body)?.groupValues?.get(1)
            val message = Regex("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
                .find(body)?.groupValues?.get(1)
                ?.replace("\\\"", "\"")?.replace("\\\\", "\\")
            val parts = listOfNotNull(
                code,
                pgCode?.let { "pg $it" },
                message?.takeIf { it.isNotBlank() }
            )
            return if (parts.isNotEmpty()) parts.joinToString(": ").take(200)
            else body.replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ").trim().take(200)
                .takeIf { it.isNotBlank() }
        }

        /** FCM token fetch retries once after this delay, then reports. */
        const val MAX_TOKEN_FETCH_RETRIES = 1
        const val TOKEN_FETCH_RETRY_DELAY_MS = 3_000L

        /** Transport failure = network; anything else = server-side error. */
        fun registrationFailureFor(error: Throwable): PushRegistrationFailure =
            if (error is IOException) PushRegistrationFailure.NETWORK
            else PushRegistrationFailure.SERVER_ERROR

        /**
         * Maps a push-tokens/test result to the one thing the user needs to
         * hear. FCM-not-configured wins over no-token (server-side root
         * cause; the token count is shown separately in Settings anyway).
         */
        fun pushTestOutcome(result: PushTestResultDto): PushTestOutcome = when {
            !result.fcmConfigured -> PushTestOutcome.FCM_NOT_CONFIGURED
            result.tokenCount <= 0 -> PushTestOutcome.NO_TOKEN
            result.sent > 0 -> PushTestOutcome.SENT
            !result.oauthOk -> PushTestOutcome.FCM_AUTH_ERROR
            else -> PushTestOutcome.SEND_FAILED
        }

        /**
         * Register unless this exact (user, student) pair is already on the
         * server. The student half matters: attendance push is targeted by
         * student_id, and at guardian login the selected child is not known
         * yet — that first registration carries student_id null, so when the
         * portal later reveals (or the guardian switches) the child, the
         * token must re-register or attendance push finds no token.
         */
        fun shouldRegister(
            force: Boolean,
            userId: String?,
            registeredUserId: String?,
            studentId: String?,
            registeredStudentId: String?
        ): Boolean {
            if (force) return true
            if (userId == null) return true
            if (registeredUserId != userId) return true
            return registeredStudentId != studentId
        }
    }
}
