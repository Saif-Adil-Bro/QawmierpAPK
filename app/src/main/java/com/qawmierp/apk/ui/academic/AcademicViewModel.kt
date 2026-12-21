package com.qawmierp.apk.ui.academic

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.*
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.AttendanceSyncWorker
import com.qawmierp.apk.core.storage.PendingAttendanceDao
import com.qawmierp.apk.core.storage.PendingAttendanceEntity
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class AcademicUiState(
    val isLoading: Boolean = false,
    val students: List<StudentDto> = emptyList(),
    val classes: List<ClassDto> = emptyList(),
    val selectedClassId: String? = null,
    val hifzLogs: List<HifzLogDto> = emptyList(),
    val kitabLogs: List<KitabLogDto> = emptyList(),
    val statusMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class AcademicViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val pendingAttendanceDao: PendingAttendanceDao,
    private val sessionManager: SessionManager,
    @ApplicationContext private val appContext: Context,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcademicUiState())
    val uiState: StateFlow<AcademicUiState> = _uiState.asStateFlow()

    private var allStudents: List<StudentDto> = emptyList()
    private val isTeacher: Boolean
        get() = sessionManager.getUser()?.role?.lowercase() in setOf("teacher", "ustad")

    private fun applyClassFilter() {
        val classId = _uiState.value.selectedClassId
        _uiState.value = _uiState.value.copy(
            students = if (classId == null) allStudents
                       else allStudents.filter { it.class_id == classId || it.classes?.id == classId }
        )
    }

    fun selectClass(classId: String?) {
        _uiState.value = _uiState.value.copy(selectedClassId = classId)
        applyClassFilter()
    }

    fun loadStudents(search: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            if (isTeacher) {
                // Teacher scope comes from the portal snapshot (own classes'
                // students), never the generic whole-madrasa list.
                when (val res = safeApiCall(json) { apiService.getTeacherPortal() }) {
                    is ApiResult.Success -> {
                        allStudents = res.data.students
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            classes = res.data.classes
                        )
                        applyClassFilter()
                        if (!search.isNullOrBlank()) {
                            _uiState.value = _uiState.value.copy(
                                students = _uiState.value.students.filter {
                                    it.full_name.contains(search, true) ||
                                        (it.roll_number ?: "").contains(search, true)
                                }
                            )
                        }
                    }
                    is ApiResult.Error ->
                        _uiState.value = _uiState.value.copy(isLoading = false, error = res.message)
                }
            } else {
                // Admin path: page through the generic list instead of a
                // silent first-20 cut-off.
                val collected = mutableListOf<StudentDto>()
                var page = 1
                var failure: String? = null
                while (page <= MAX_PAGES) {
                    when (val res = safeApiCall(json) {
                        apiService.getStudents(page = page, limit = PAGE_SIZE, search = search)
                    }) {
                        is ApiResult.Success -> {
                            collected += res.data
                            if (res.data.size < PAGE_SIZE) break
                            page++
                        }
                        is ApiResult.Error -> { failure = res.message; break }
                    }
                }
                if (failure != null && collected.isEmpty()) {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = failure)
                } else {
                    allStudents = collected
                    _uiState.value = _uiState.value.copy(isLoading = false, error = failure)
                    applyClassFilter()
                }
            }
        }
    }

    fun submitBulkAttendance(date: String, records: List<BulkAttendanceRecordDto>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null, error = null)
            val req = BulkAttendanceRequest(date, records)
            when (val res = safeApiCall(json) { apiService.submitBulkAttendance(req) }) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        statusMessage = "হাজিরা সফলভাবে সার্ভারে সংরক্ষিত হয়েছে (${res.data.savedCount} জন)।"
                    )
                }
                is ApiResult.Error -> {
                    if (res.isNetworkError) {
                        // Only a transport failure goes to the offline queue;
                        // a server rejection (4xx/5xx) is shown, not queued.
                        pendingAttendanceDao.insert(
                            PendingAttendanceEntity(date = date, payloadJson = json.encodeToString(req))
                        )
                        val workReq = OneTimeWorkRequestBuilder<AttendanceSyncWorker>()
                            .setConstraints(
                                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                            )
                            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                            .build()
                        WorkManager.getInstance(appContext).enqueueUniqueWork(
                            "sync_attendance",
                            ExistingWorkPolicy.APPEND_OR_REPLACE,
                            workReq
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            statusMessage = "অফলাইনে সংরক্ষিত হয়েছে। ইন্টারনেট পেলে স্বয়ংক্রিয়ভাবে সিঙ্ক হবে।"
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "হাজিরা সংরক্ষণ করা যায়নি: ${res.message}"
                        )
                    }
                }
            }
        }
    }

    fun submitHifzEntries(requests: List<CreateHifzLogRequest>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null, error = null)
            var failed = 0
            var firstError: String? = null
            requests.forEach { r ->
                val res = safeApiCall(json) { apiService.createHifzLog(r) }
                if (res is ApiResult.Error) { failed++; if (firstError == null) firstError = res.message }
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                statusMessage = if (failed == 0) "হিফজ এন্ট্রি সফলভাবে সংরক্ষিত হয়েছে।" else null,
                error = if (failed > 0) "$failed টি এন্ট্রি সংরক্ষণ করা যায়নি। ${firstError ?: ""}" else null
            )
            loadHifzAndKitab()
        }
    }

    fun submitKitabEntries(requests: List<CreateKitabLogRequest>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null, error = null)
            var failed = 0
            var firstError: String? = null
            requests.forEach { r ->
                val res = safeApiCall(json) { apiService.createKitabLog(r) }
                if (res is ApiResult.Error) { failed++; if (firstError == null) firstError = res.message }
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                statusMessage = if (failed == 0) "আজকের কিতাব পাঠ সফলভাবে সংরক্ষিত হয়েছে!" else null,
                error = if (failed > 0) "$failed টি এন্ট্রি সংরক্ষণ করা যায়নি। ${firstError ?: ""}" else null
            )
            loadHifzAndKitab()
        }
    }

    fun loadHifzAndKitab() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val hifz = safeApiCall(json) { apiService.getHifzLogs() }
            val kitab = safeApiCall(json) { apiService.getKitabLogs() }
            val errors = listOfNotNull(
                (hifz as? ApiResult.Error)?.message,
                (kitab as? ApiResult.Error)?.message
            )
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                hifzLogs = (hifz as? ApiResult.Success)?.data ?: _uiState.value.hifzLogs,
                kitabLogs = (kitab as? ApiResult.Success)?.data ?: _uiState.value.kitabLogs,
                error = if (errors.isEmpty()) _uiState.value.error
                        else "তথ্য লোড করা যায়নি: ${errors.first()}"
            )
        }
    }

    companion object {
        private const val PAGE_SIZE = 100
        private const val MAX_PAGES = 20
    }
}
