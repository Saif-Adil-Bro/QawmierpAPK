package com.qawmierp.apk.ui.academic

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.qawmierp.apk.R
import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.*
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.AttendanceSyncWorker
import com.qawmierp.apk.core.storage.HifzSyncWorker
import com.qawmierp.apk.core.storage.KitabSyncWorker
import com.qawmierp.apk.core.storage.PendingAttendanceDao
import com.qawmierp.apk.core.storage.PendingAttendanceEntity
import com.qawmierp.apk.core.storage.PendingHifzDao
import com.qawmierp.apk.core.storage.PendingHifzEntity
import com.qawmierp.apk.core.storage.PendingKitabDao
import com.qawmierp.apk.core.storage.PendingKitabEntity
import com.qawmierp.apk.core.storage.QueuePolicy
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
    val error: String? = null,
    val pendingHifzCount: Int = 0,
    val pendingKitabCount: Int = 0,
    val syncError: String? = null
)

/** One student's hifz draft from the entry screen, with its class for the
 * roster-scoped portal submit (current_class_id). */
data class HifzEntryDraft(
    val studentId: String,
    val classId: String?,
    val sabak: String,
    val sabqi: String? = null,
    val manzil: String? = null
)

@HiltViewModel
class AcademicViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val pendingAttendanceDao: PendingAttendanceDao,
    private val pendingHifzDao: PendingHifzDao,
    private val pendingKitabDao: PendingKitabDao,
    private val sessionManager: SessionManager,
    @ApplicationContext private val appContext: Context,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcademicUiState())
    val uiState: StateFlow<AcademicUiState> = _uiState.asStateFlow()

    private var allStudents: List<StudentDto> = emptyList()
    private val role: String? get() = sessionManager.getUser()?.role
    private val isTeacher: Boolean get() = RoleRouter.isTeacher(role)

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
        // Portal (student/guardian/unknown) roles never touch the generic
        // whole-madrasa list — the server 403s it for them by design.
        if (!isTeacher && !RoleRouter.isAdmin(role)) {
            _uiState.value = _uiState.value.copy(
                isLoading = false, students = emptyList(),
                error = AppStrings.get(R.string.misc_portal_scope_only)
            )
            return
        }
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
                                    it.displayName.contains(search, true) ||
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

    private fun enqueueSync(uniqueName: String, worker: Class<out ListenableWorker>) {
        val workReq = OneTimeWorkRequest.Builder(worker)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            uniqueName,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            workReq
        )
    }

    fun refreshPendingCounts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                pendingHifzCount = runCatching { pendingHifzDao.count() }.getOrDefault(0),
                pendingKitabCount = runCatching { pendingKitabDao.count() }.getOrDefault(0),
                syncError = sessionManager.getLastSyncError()
            )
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
                        statusMessage = AppStrings.get(R.string.misc_attendance_saved_server, res.data.savedCount)
                    )
                }
                is ApiResult.Error -> {
                    if (QueuePolicy.shouldQueue(res.isNetworkError)) {
                        // Only a transport failure goes to the offline queue;
                        // a server rejection (4xx/5xx) is shown, not queued.
                        pendingAttendanceDao.insert(
                            PendingAttendanceEntity(date = date, payloadJson = json.encodeToString(req))
                        )
                        enqueueSync("sync_attendance", AttendanceSyncWorker::class.java)
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            statusMessage = AppStrings.get(R.string.misc_saved_offline_sync)
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = AppStrings.get(R.string.misc_attendance_save_failed, res.message)
                        )
                    }
                }
            }
        }
    }

    fun submitHifzEntries(date: String, drafts: List<HifzEntryDraft>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null, error = null)
            if (drafts.isEmpty()) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = AppStrings.get(R.string.misc_no_sabak_entry))
                return@launch
            }
            if (!isTeacher && !RoleRouter.isAdmin(role)) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false, error = AppStrings.get(R.string.misc_portal_scope_only)
                )
                return@launch
            }
            if (!isTeacher) {
                // Admin path keeps the generic endpoint (portal POST is teacher-only).
                var failed = 0
                var firstError: String? = null
                drafts.forEach { d ->
                    val res = safeApiCall(json) {
                        apiService.createHifzLog(
                            CreateHifzLogRequest(d.studentId, date, d.sabak, d.sabqi, d.manzil)
                        )
                    }
                    if (res is ApiResult.Error) { failed++; if (firstError == null) firstError = res.message }
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    statusMessage = if (failed == 0) AppStrings.get(R.string.misc_hifz_entry_saved) else null,
                    error = if (failed > 0) AppStrings.get(R.string.misc_entries_save_failed, failed, firstError ?: "") else null
                )
                loadHifzAndKitab()
                return@launch
            }
            // Teacher path: roster-scoped portal submit, grouped by class.
            val byClass = drafts.groupBy { it.classId ?: _uiState.value.selectedClassId }
            if (byClass.keys.any { it.isNullOrBlank() }) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = AppStrings.get(R.string.misc_select_jamaat_unknown_sabak)
                )
                return@launch
            }
            var saved = 0
            var queued = 0
            var firstError: String? = null
            byClass.forEach { (classId, classDrafts) ->
                val req = HifzPortalSubmitRequest(
                    current_class_id = classId!!,
                    current_date = date,
                    records = classDrafts.map {
                        HifzPortalRecordDto(
                            student_id = it.studentId,
                            sabak_lines = it.sabak,
                            saboki_pages = it.sabqi,
                            amukhta_amount = it.manzil
                        )
                    }
                )
                when (val res = safeApiCall(json) { apiService.submitTeacherHifz(req) }) {
                    is ApiResult.Success -> saved += classDrafts.size
                    is ApiResult.Error -> {
                        if (QueuePolicy.shouldQueue(res.isNetworkError)) {
                            pendingHifzDao.insert(
                                PendingHifzEntity(payloadJson = json.encodeToString(req))
                            )
                            enqueueSync("sync_hifz", HifzSyncWorker::class.java)
                            queued += classDrafts.size
                        } else if (firstError == null) {
                            firstError = res.message
                        }
                    }
                }
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                statusMessage = when {
                    queued > 0 && saved > 0 ->
                        AppStrings.get(R.string.misc_entries_saved_queued, saved, queued)
                    queued > 0 -> AppStrings.get(R.string.misc_saved_offline_sync)
                    firstError == null -> AppStrings.get(R.string.misc_hifz_entry_saved)
                    else -> null
                },
                error = firstError?.let { AppStrings.get(R.string.misc_hifz_entry_save_failed, it) }
            )
            refreshPendingCounts()
            loadHifzAndKitab()
        }
    }

    fun submitKitabEntries(requests: List<CreateKitabLogRequest>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null, error = null)
            var saved = 0
            var queued = 0
            var failed = 0
            var firstError: String? = null
            requests.forEach { r ->
                when (val res = safeApiCall(json) { apiService.createKitabLog(r) }) {
                    is ApiResult.Success -> saved++
                    is ApiResult.Error -> {
                        if (QueuePolicy.shouldQueue(res.isNetworkError)) {
                            pendingKitabDao.insert(
                                PendingKitabEntity(payloadJson = json.encodeToString(r))
                            )
                            enqueueSync("sync_kitab", KitabSyncWorker::class.java)
                            queued++
                        } else {
                            failed++
                            if (firstError == null) firstError = res.message
                        }
                    }
                }
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                statusMessage = when {
                    queued > 0 -> AppStrings.get(R.string.misc_saved_offline_count, queued)
                    failed == 0 -> AppStrings.get(R.string.misc_todays_kitab_saved)
                    else -> null
                },
                error = if (failed > 0) AppStrings.get(R.string.misc_entries_save_failed, failed, firstError ?: "") else null
            )
            refreshPendingCounts()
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
                        else AppStrings.get(R.string.misc_data_load_failed, errors.first())
            )
        }
    }

    companion object {
        private const val PAGE_SIZE = 100
        private const val MAX_PAGES = 20
    }
}
