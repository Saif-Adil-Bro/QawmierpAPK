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
import com.qawmierp.apk.core.network.dto.PushTokenRequest
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Batch B (FCM push): notification channel, device-token registration with
 * POST /api/mobile/push-tokens, and the pending deep link a notification tap
 * leaves for AppNavGraph. All failures are fail-soft — push must never break
 * login or the portals (e.g. no Play services, server key not set yet).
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
        runCatching {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                val token = if (task.isSuccessful) task.result else null
                if (!token.isNullOrBlank()) onTokenAvailable(token, force)
            }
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
        ) return
        scope.launch {
            runCatching {
                val response = apiService.registerPushToken(
                    PushTokenRequest(
                        token = token,
                        platform = "android",
                        deviceId = deviceId(),
                        deviceName = deviceName(),
                        studentId = studentId
                    )
                )
                if (response.isSuccessful && userId != null) {
                    sessionManager.setFcmRegisteredUserId(userId)
                    sessionManager.setFcmRegisteredStudentId(studentId)
                }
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
