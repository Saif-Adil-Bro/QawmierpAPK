package com.qawmierp.apk.core.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.qawmierp.apk.BuildConfig
import com.qawmierp.apk.core.auth.SelectedMadrasa
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.MadrasaDto
import com.qawmierp.apk.core.network.dto.UserDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "qawmierp_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _languageFlow = MutableStateFlow(getLanguage().also { AppStrings.setLanguage(it) })
    val languageFlow: StateFlow<String> = _languageFlow.asStateFlow()

    /**
     * Signed-in user as observable state: role routing derives from this,
     * so login / getMe role change / logout / expiry all re-route the UI
     * (no remembered synthetic role that process death resets to admin).
     */
    private val _userFlow = MutableStateFlow<UserDto?>(null)
    val userFlow: StateFlow<UserDto?> = _userFlow.asStateFlow()

    private val _attendanceSyncErrorFlow = MutableStateFlow<String?>(null)
    val attendanceSyncErrorFlow: StateFlow<String?> = _attendanceSyncErrorFlow.asStateFlow()

    init {
        _userFlow.value = getUser()
        _attendanceSyncErrorFlow.value = prefs.getString(KEY_LAST_ATTENDANCE_SYNC_ERROR, null)
    }

    private val _sessionExpiredFlow = MutableStateFlow(false)
    val sessionExpiredFlow: StateFlow<Boolean> = _sessionExpiredFlow.asStateFlow()

    fun saveSession(
        accessToken: String,
        refreshToken: String,
        user: UserDto,
        madrasa: MadrasaDto?
    ) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_USER, json.encodeToString(user))
            .apply {
                // Merge, never blind-overwrite: an auth payload with a
                // blank logo_url must not erase a logo the portal
                // snapshot already taught the session.
                val merged = mergeMadrasaIdentity(getMadrasa(), madrasa)
                if (merged != null) putString(KEY_MADRASA, json.encodeToString(merged))
            }
            .apply()
        _userFlow.value = user
        _sessionExpiredFlow.value = false
    }

    fun updateTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)
    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    fun getUser(): UserDto? {
        val raw = prefs.getString(KEY_USER, null) ?: return null
        return runCatching { json.decodeFromString<UserDto>(raw) }.getOrNull()
    }

    fun getMadrasa(): MadrasaDto? {
        val raw = prefs.getString(KEY_MADRASA, null) ?: return null
        return runCatching { json.decodeFromString<MadrasaDto>(raw) }.getOrNull()
    }

    /**
     * Fold a portal snapshot's madrasa (name/address/logo) into the
     * session. Repairs sessions saved before the server sent logo_url:
     * the stored blank logo is replaced by the portal logo, and every
     * surface reading [getMadrasa] (admin drawer, documents fallback)
     * picks it up without a re-login. Returns the merged identity.
     */
    fun updateMadrasaFromPortal(incoming: MadrasaDto?): MadrasaDto? {
        val merged = mergeMadrasaIdentity(getMadrasa(), incoming) ?: return null
        prefs.edit().putString(KEY_MADRASA, json.encodeToString(merged)).apply()
        return merged
    }

    fun getBaseUrl(): String {
        val custom = prefs.getString(KEY_BASE_URL, null)?.trim()
        // Ignore any stored override that is not one of our own hosts.
        val url = if (ServerUrlPolicy.isAllowed(custom)) custom!! else BuildConfig.DEFAULT_BASE_URL
        return if (url.endsWith("/")) url else "$url/"
    }

    fun setBaseUrl(url: String) {
        if (!ServerUrlPolicy.isAllowed(url)) return
        prefs.edit().putString(KEY_BASE_URL, url.trim()).apply()
    }

    fun getApiKey(): String {
        val custom = prefs.getString(KEY_API_KEY, null)?.trim()
        return if (!custom.isNullOrEmpty()) custom else BuildConfig.MOBILE_API_KEY
    }

    fun setApiKey(apiKey: String) {
        prefs.edit().putString(KEY_API_KEY, apiKey.trim()).apply()
    }

    /** Default language is Bangla; only an explicit user pick changes it. */
    fun getLanguage(): String =
        prefs.getString(KEY_LANGUAGE, "bn")?.takeIf { it == "bn" || it == "en" } ?: "bn"

    fun setLanguage(lang: String) {
        prefs.edit().putString(KEY_LANGUAGE, lang).apply()
        AppStrings.setLanguage(lang)
        _languageFlow.value = lang
    }

    /** Guardian's selected child, shared across portal sub-pages and Fees. */
    fun getSelectedStudentId(): String? = prefs.getString(KEY_SELECTED_STUDENT, null)
    fun setSelectedStudentId(id: String?) {
        prefs.edit().apply {
            if (id.isNullOrBlank()) remove(KEY_SELECTED_STUDENT) else putString(KEY_SELECTED_STUDENT, id)
        }.apply()
    }

    /** Last known app-version info, cached so the update gate works offline. */
    fun saveAppVersion(minSupported: Int, latest: Int, updateUrl: String?, messageBn: String) {
        prefs.edit()
            .putInt(KEY_APP_MIN_VERSION, minSupported)
            .putInt(KEY_APP_LATEST_VERSION, latest)
            .putString(KEY_APP_UPDATE_URL, updateUrl)
            .putString(KEY_APP_UPDATE_MESSAGE, messageBn)
            .apply()
    }

    fun getCachedAppVersion(): Triple<Int, Int, Pair<String?, String>>? {
        if (!prefs.contains(KEY_APP_MIN_VERSION)) return null
        return Triple(
            prefs.getInt(KEY_APP_MIN_VERSION, 1),
            prefs.getInt(KEY_APP_LATEST_VERSION, 1),
            prefs.getString(KEY_APP_UPDATE_URL, null) to
                (prefs.getString(KEY_APP_UPDATE_MESSAGE, "") ?: "")
        )
    }

    /** Last permanent offline-sync failure, surfaced in the hifz/kitab UI. */
    fun setLastSyncError(message: String?) {
        prefs.edit().apply {
            if (message.isNullOrBlank()) remove(KEY_LAST_SYNC_ERROR)
            else putString(KEY_LAST_SYNC_ERROR, message)
        }.apply()
    }

    fun getLastSyncError(): String? = prefs.getString(KEY_LAST_SYNC_ERROR, null)

    /** Last offline-attendance sync failure (permanent or transient); never dropped silently. */
    fun setLastAttendanceSyncError(message: String?) {
        val clean = message?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit().apply {
            if (clean == null) remove(KEY_LAST_ATTENDANCE_SYNC_ERROR)
            else putString(KEY_LAST_ATTENDANCE_SYNC_ERROR, clean)
        }.apply()
        _attendanceSyncErrorFlow.value = clean
    }

    fun getLastAttendanceSyncError(): String? =
        prefs.getString(KEY_LAST_ATTENDANCE_SYNC_ERROR, null).also {
            if (_attendanceSyncErrorFlow.value != it) _attendanceSyncErrorFlow.value = it
        }

    /** Cache scope so one user's offline portal data never shows to another. */
    fun cacheScope(): String {
        val user = getUser()
        return "${user?.madrasa_id ?: "no-tenant"}_${user?.id ?: "no-user"}"
    }

    /** FCM device token last seen on this phone (Batch B push). */
    fun getFcmToken(): String? = prefs.getString(KEY_FCM_TOKEN, null)
    fun setFcmToken(token: String?) {
        prefs.edit().apply {
            if (token.isNullOrBlank()) remove(KEY_FCM_TOKEN) else putString(KEY_FCM_TOKEN, token)
        }.apply()
    }

    /** User id the current FCM token was last registered for on the server. */
    fun getFcmRegisteredUserId(): String? = prefs.getString(KEY_FCM_REGISTERED_USER, null)
    fun setFcmRegisteredUserId(userId: String?) {
        prefs.edit().apply {
            if (userId.isNullOrBlank()) remove(KEY_FCM_REGISTERED_USER)
            else putString(KEY_FCM_REGISTERED_USER, userId)
        }.apply()
    }

    /**
     * Student id the current FCM token was last registered with. Attendance
     * push is targeted by student_id server-side, so a token registered at
     * guardian login (selected child not known yet, student_id null) must
     * re-register once the portal reveals the child — this marker is how
     * PushManager knows the server row is stale.
     */
    fun getFcmRegisteredStudentId(): String? = prefs.getString(KEY_FCM_REGISTERED_STUDENT, null)
    fun setFcmRegisteredStudentId(studentId: String?) {
        prefs.edit().apply {
            if (studentId.isNullOrBlank()) remove(KEY_FCM_REGISTERED_STUDENT)
            else putString(KEY_FCM_REGISTERED_STUDENT, studentId)
        }.apply()
    }

    /**
     * Madrasa picked on the login screen (name/logo/slug + tab, no
     * credentials). Deliberately NOT cleared by [clearSession]: after
     * logout the login screen still opens on that madrasa, ছবক-style.
     * Only the explicit "change madrasa" action clears it.
     */
    fun getSelectedMadrasa(): SelectedMadrasa? {
        val raw = prefs.getString(KEY_SELECTED_MADRASA, null) ?: return null
        return runCatching { json.decodeFromString<SelectedMadrasa>(raw) }.getOrNull()
    }

    fun setSelectedMadrasa(selected: SelectedMadrasa?) {
        prefs.edit().apply {
            if (selected == null) remove(KEY_SELECTED_MADRASA)
            else putString(KEY_SELECTED_MADRASA, json.encodeToString(selected))
        }.apply()
    }

    fun clearSession(expired: Boolean = false) {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER)
            .remove(KEY_MADRASA)
            .remove(KEY_SELECTED_STUDENT)
            .remove(KEY_LAST_SYNC_ERROR)
            .remove(KEY_LAST_ATTENDANCE_SYNC_ERROR)
            .remove(KEY_FCM_REGISTERED_USER)
            .remove(KEY_FCM_REGISTERED_STUDENT)
            .apply()
        _userFlow.value = null
        _attendanceSyncErrorFlow.value = null
        if (expired) _sessionExpiredFlow.value = true
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER = "user_json"
        private const val KEY_MADRASA = "madrasa_json"
        private const val KEY_BASE_URL = "custom_base_url"
        private const val KEY_API_KEY = "custom_api_key"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_SELECTED_STUDENT = "selected_student_id"
        private const val KEY_SELECTED_MADRASA = "selected_madrasa_json"
        private const val KEY_APP_MIN_VERSION = "app_min_version"
        private const val KEY_APP_LATEST_VERSION = "app_latest_version"
        private const val KEY_APP_UPDATE_URL = "app_update_url"
        private const val KEY_APP_UPDATE_MESSAGE = "app_update_message"
        private const val KEY_LAST_SYNC_ERROR = "last_sync_error"
        private const val KEY_LAST_ATTENDANCE_SYNC_ERROR = "last_attendance_sync_error"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_FCM_REGISTERED_USER = "fcm_registered_user_id"
        private const val KEY_FCM_REGISTERED_STUDENT = "fcm_registered_student_id"
    }
}
