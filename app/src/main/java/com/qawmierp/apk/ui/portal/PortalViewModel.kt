package com.qawmierp.apk.ui.portal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.isWithinLoadTtl
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.MessagingApiService
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.MadrasaDto
import com.qawmierp.apk.core.network.dto.StudentPortalDto
import com.qawmierp.apk.core.network.dto.TeacherPortalDto
import com.qawmierp.apk.core.network.dto.UserDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.push.PushManager
import com.qawmierp.apk.core.storage.AttendanceSyncCoordinator
import com.qawmierp.apk.core.storage.PendingAttendanceDao
import com.qawmierp.apk.core.storage.PortalCacheDao
import com.qawmierp.apk.core.storage.PortalCacheEntity
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class StudentPortalUiState(
    val isLoading: Boolean = true,
    val data: StudentPortalDto? = null,
    val isOfflineCache: Boolean = false,
    val error: String? = null,
    val userFullName: String = AppStrings.get(R.string.portal_guardian)
)

data class TeacherPortalUiState(
    val isLoading: Boolean = true,
    val data: TeacherPortalDto? = null,
    val isOfflineCache: Boolean = false,
    val error: String? = null,
    val userFullName: String = AppStrings.get(R.string.portal_respected_teacher),
    val sessionMadrasa: MadrasaDto? = null
)

@HiltViewModel
class PortalViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val messagingApi: MessagingApiService,
    private val portalCacheDao: PortalCacheDao,
    private val pendingAttendanceDao: PendingAttendanceDao,
    private val attendanceSyncCoordinator: AttendanceSyncCoordinator,
    private val sessionManager: SessionManager,
    private val pushManager: PushManager,
    private val json: Json
) : ViewModel() {

    private val initialUserName: String =
        sessionManager.getUser()?.full_name?.takeIf { it.isNotBlank() } ?: ""

    val sessionUser: StateFlow<UserDto?> = sessionManager.userFlow

    val pendingAttendanceCount: StateFlow<Int> = pendingAttendanceDao.countFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val attendanceSyncError: StateFlow<String?> = sessionManager.attendanceSyncErrorFlow

    private val _isSyncingAttendance = MutableStateFlow(false)
    val isSyncingAttendance: StateFlow<Boolean> = _isSyncingAttendance.asStateFlow()

    private val _studentState = MutableStateFlow(
        StudentPortalUiState(userFullName = initialUserName.ifBlank { AppStrings.get(R.string.portal_guardian) })
    )
    val studentState: StateFlow<StudentPortalUiState> = _studentState.asStateFlow()

    private val _teacherState = MutableStateFlow(
        TeacherPortalUiState(
            userFullName = initialUserName.ifBlank { AppStrings.get(R.string.portal_respected_teacher) },
            sessionMadrasa = sessionManager.getMadrasa()
        )
    )
    val teacherState: StateFlow<TeacherPortalUiState> = _teacherState.asStateFlow()

    /** Unread notification count for the badge; refreshed on portal load
     * (and therefore after returning from the notifications screen). */
    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    /** Messaging totalUnread for the বার্তা nav badge (Batch 25B-2). */
    private val _messagingUnread = MutableStateFlow(0)
    val messagingUnread: StateFlow<Int> = _messagingUnread.asStateFlow()

    // Batch 27 B2: last successful network load per portal (60s TTL).
    private var studentLoadedAtMs: Long = 0L
    private var studentLoadedId: String? = null
    private var teacherLoadedAtMs: Long = 0L

    /** Logout / new user: drop the previous user's portal data and badges. */
    fun reset() {
        studentLoadedAtMs = 0L
        studentLoadedId = null
        teacherLoadedAtMs = 0L
        _unreadCount.value = 0
        _messagingUnread.value = 0
        _studentState.value = StudentPortalUiState(
            userFullName = sessionManager.getUser()?.full_name?.takeIf { it.isNotBlank() }
                ?: AppStrings.get(R.string.portal_guardian)
        )
        _teacherState.value = TeacherPortalUiState(
            userFullName = sessionManager.getUser()?.full_name?.takeIf { it.isNotBlank() }
                ?: AppStrings.get(R.string.portal_respected_teacher),
            sessionMadrasa = sessionManager.getMadrasa()
        )
    }

    /** Forces the next Teacher Home visit to refresh KPI / pending / notices. */
    fun invalidateTeacherCache() {
        teacherLoadedAtMs = 0L
    }

    fun retryPendingAttendance() {
        if (_isSyncingAttendance.value) return
        viewModelScope.launch {
            _isSyncingAttendance.value = true
            val summary = attendanceSyncCoordinator.syncPending()
            _isSyncingAttendance.value = false
            if (summary.syncedCount > 0) {
                loadTeacherPortal(forceRefresh = true)
            }
        }
    }

    fun dismissAttendanceSyncError() {
        sessionManager.setLastAttendanceSyncError(null)
    }

    fun refreshMessagingUnread(studentId: String? = null) {
        viewModelScope.launch {
            val res = safeApiCall(json) {
                messagingApi.getConversations(studentId = studentId, limit = 1)
            }
            if (res is ApiResult.Success) {
                _messagingUnread.value = res.meta?.totalUnread ?: 0
            }
        }
    }

    fun refreshUnreadCount() {
        viewModelScope.launch {
            val res = safeApiCall(json) { apiService.getNotifications(limit = 1) }
            if (res is ApiResult.Success) {
                _unreadCount.value = res.meta?.unread_count ?: 0
            }
        }
    }

    fun loadStudentPortal(studentId: String? = null, forceRefresh: Boolean = false) {
        refreshUnreadCount()
        refreshMessagingUnread(studentId ?: sessionManager.getSelectedStudentId())
        // Selected child is remembered (SessionManager) so sub-pages and
        // Fees keep showing the same child the guardian picked.
        val effectiveId = studentId ?: sessionManager.getSelectedStudentId()
        if (studentId != null) {
            sessionManager.setSelectedStudentId(studentId)
            // Child switch: attendance push targets student_id, keep the
            // server token row pointing at the selected child.
            pushManager.registerCurrentToken()
        }
        // TTL: same child, data already shown, loaded <60s ago -> no network.
        if (!forceRefresh && _studentState.value.data != null &&
            studentLoadedId == effectiveId &&
            isWithinLoadTtl(studentLoadedAtMs, System.currentTimeMillis())
        ) return
        viewModelScope.launch {
            val cacheKey = "student_portal_${sessionManager.cacheScope()}_${effectiveId ?: "default"}"
            val cachedEntity = portalCacheDao.get(cacheKey)
            val cached = cachedEntity?.let {
                runCatching { json.decodeFromString<StudentPortalDto>(it.payloadJson) }.getOrNull()
            }
            // Cache-first: show cached portal immediately, refresh behind it.
            // The offline badge is set only if the refresh actually fails.
            if (cached != null) sessionManager.updateMadrasaFromPortal(cached.madrasa)
            if (cached != null && (_studentState.value.data == null || studentLoadedId != effectiveId)) {
                _studentState.value = _studentState.value.copy(
                    isLoading = true, data = cached, isOfflineCache = false, error = null
                )
            } else {
                _studentState.value = _studentState.value.copy(isLoading = true, error = null)
            }
            // Fresh cache (<60s) already on screen: skip the network round-trip.
            if (!forceRefresh && cached != null && cachedEntity != null &&
                isWithinLoadTtl(cachedEntity.updatedAt, System.currentTimeMillis())
            ) {
                studentLoadedAtMs = cachedEntity.updatedAt
                studentLoadedId = effectiveId
                _studentState.value = _studentState.value.copy(isLoading = false)
                return@launch
            }
            when (val result = safeApiCall(json) { apiService.getStudentPortal(effectiveId) }) {
                is ApiResult.Success -> {
                    sessionManager.updateMadrasaFromPortal(result.data.madrasa)
                    result.data.active_student?.id?.let { sessionManager.setSelectedStudentId(it) }
                    // The selected child is known now (it was not at login):
                    // re-register the FCM token with student_id so attendance
                    // push can find this device. No-op if already current.
                    pushManager.registerCurrentToken()
                    portalCacheDao.upsert(PortalCacheEntity(cacheKey, json.encodeToString(result.data)))
                    studentLoadedAtMs = System.currentTimeMillis()
                    studentLoadedId = effectiveId
                    _studentState.value = _studentState.value.copy(
                        isLoading = false,
                        data = result.data,
                        isOfflineCache = false,
                        error = null
                    )
                }
                is ApiResult.Error -> {
                    val shown = (if (studentLoadedId == effectiveId) _studentState.value.data else null) ?: cached
                    _studentState.value = _studentState.value.copy(
                        isLoading = false,
                        data = shown,
                        isOfflineCache = shown != null,
                        error = if (shown == null) result.message else null
                    )
                }
            }
        }
    }

    fun loadTeacherPortal(forceRefresh: Boolean = false) {
        refreshUnreadCount()
        refreshMessagingUnread()
        sessionManager.getLastAttendanceSyncError()
        if (!forceRefresh && _teacherState.value.data != null &&
            isWithinLoadTtl(teacherLoadedAtMs, System.currentTimeMillis())
        ) return
        viewModelScope.launch {
            val cacheKey = "teacher_portal_${sessionManager.cacheScope()}"
            val cachedEntity = portalCacheDao.get(cacheKey)
            val cached = cachedEntity?.let {
                runCatching { json.decodeFromString<TeacherPortalDto>(it.payloadJson) }.getOrNull()
            }
            // Cache-first: show cached portal immediately, refresh behind it.
            if (cached != null) sessionManager.updateMadrasaFromPortal(cached.resolvedMadrasa)
            if (cached != null && _teacherState.value.data == null) {
                _teacherState.value = _teacherState.value.copy(
                    isLoading = true,
                    data = cached,
                    isOfflineCache = false,
                    error = null,
                    sessionMadrasa = sessionManager.getMadrasa()
                )
            } else {
                _teacherState.value = _teacherState.value.copy(
                    isLoading = true,
                    error = null,
                    sessionMadrasa = sessionManager.getMadrasa()
                )
            }
            if (!forceRefresh && cached != null && cachedEntity != null &&
                isWithinLoadTtl(cachedEntity.updatedAt, System.currentTimeMillis())
            ) {
                teacherLoadedAtMs = cachedEntity.updatedAt
                _teacherState.value = _teacherState.value.copy(isLoading = false)
                return@launch
            }
            when (val result = safeApiCall(json) { apiService.getTeacherPortal() }) {
                is ApiResult.Success -> {
                    val mergedMadrasa = sessionManager.updateMadrasaFromPortal(result.data.resolvedMadrasa)
                    portalCacheDao.upsert(PortalCacheEntity(cacheKey, json.encodeToString(result.data)))
                    teacherLoadedAtMs = System.currentTimeMillis()
                    _teacherState.value = _teacherState.value.copy(
                        isLoading = false,
                        data = result.data,
                        isOfflineCache = false,
                        error = null,
                        sessionMadrasa = mergedMadrasa ?: sessionManager.getMadrasa()
                    )
                }
                is ApiResult.Error -> {
                    val shown = _teacherState.value.data ?: cached
                    _teacherState.value = _teacherState.value.copy(
                        isLoading = false,
                        data = shown,
                        isOfflineCache = shown != null,
                        error = if (shown == null) result.message else null
                    )
                }
            }
        }
    }
}
