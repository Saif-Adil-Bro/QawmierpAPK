package com.qawmierp.apk.ui.portal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.MessagingApiService
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.StudentPortalDto
import com.qawmierp.apk.core.network.dto.TeacherPortalDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.PortalCacheDao
import com.qawmierp.apk.core.storage.PortalCacheEntity
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val userFullName: String = AppStrings.get(R.string.portal_respected_teacher)
)

@HiltViewModel
class PortalViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val messagingApi: MessagingApiService,
    private val portalCacheDao: PortalCacheDao,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val initialUserName: String =
        sessionManager.getUser()?.full_name?.takeIf { it.isNotBlank() } ?: ""

    private val _studentState = MutableStateFlow(
        StudentPortalUiState(userFullName = initialUserName.ifBlank { AppStrings.get(R.string.portal_guardian) })
    )
    val studentState: StateFlow<StudentPortalUiState> = _studentState.asStateFlow()

    private val _teacherState = MutableStateFlow(
        TeacherPortalUiState(userFullName = initialUserName.ifBlank { AppStrings.get(R.string.portal_respected_teacher) })
    )
    val teacherState: StateFlow<TeacherPortalUiState> = _teacherState.asStateFlow()

    /** Unread notification count for the badge; refreshed on portal load
     * (and therefore after returning from the notifications screen). */
    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    /** Messaging totalUnread for the বার্তা nav badge (Batch 25B-2). */
    private val _messagingUnread = MutableStateFlow(0)
    val messagingUnread: StateFlow<Int> = _messagingUnread.asStateFlow()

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

    fun loadStudentPortal(studentId: String? = null) {
        refreshUnreadCount()
        refreshMessagingUnread(studentId ?: sessionManager.getSelectedStudentId())
        // Selected child is remembered (SessionManager) so sub-pages and
        // Fees keep showing the same child the guardian picked.
        val effectiveId = studentId ?: sessionManager.getSelectedStudentId()
        if (studentId != null) sessionManager.setSelectedStudentId(studentId)
        viewModelScope.launch {
            _studentState.value = _studentState.value.copy(isLoading = true, error = null)
            val cacheKey = "student_portal_${sessionManager.cacheScope()}_${effectiveId ?: "default"}"
            when (val result = safeApiCall(json) { apiService.getStudentPortal(effectiveId) }) {
                is ApiResult.Success -> {
                    result.data.active_student?.id?.let { sessionManager.setSelectedStudentId(it) }
                    portalCacheDao.upsert(PortalCacheEntity(cacheKey, json.encodeToString(result.data)))
                    _studentState.value = _studentState.value.copy(
                        isLoading = false,
                        data = result.data,
                        isOfflineCache = false,
                        error = null
                    )
                }
                is ApiResult.Error -> {
                    val cached = portalCacheDao.get(cacheKey)?.let {
                        runCatching { json.decodeFromString<StudentPortalDto>(it.payloadJson) }.getOrNull()
                    }
                    _studentState.value = _studentState.value.copy(
                        isLoading = false,
                        data = cached,
                        isOfflineCache = cached != null,
                        error = if (cached == null) result.message else null
                    )
                }
            }
        }
    }

    fun loadTeacherPortal() {
        refreshUnreadCount()
        refreshMessagingUnread()
        viewModelScope.launch {
            _teacherState.value = _teacherState.value.copy(isLoading = true, error = null)
            val cacheKey = "teacher_portal_${sessionManager.cacheScope()}"
            when (val result = safeApiCall(json) { apiService.getTeacherPortal() }) {
                is ApiResult.Success -> {
                    portalCacheDao.upsert(PortalCacheEntity(cacheKey, json.encodeToString(result.data)))
                    _teacherState.value = _teacherState.value.copy(
                        isLoading = false,
                        data = result.data,
                        isOfflineCache = false,
                        error = null
                    )
                }
                is ApiResult.Error -> {
                    val cached = portalCacheDao.get(cacheKey)?.let {
                        runCatching { json.decodeFromString<TeacherPortalDto>(it.payloadJson) }.getOrNull()
                    }
                    _teacherState.value = _teacherState.value.copy(
                        isLoading = false,
                        data = cached,
                        isOfflineCache = cached != null,
                        error = if (cached == null) result.message else null
                    )
                }
            }
        }
    }
}
