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
import com.qawmierp.apk.core.storage.AttendanceSyncCoordinator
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Pure attendance prefill helper: extracts today's already-marked statuses
 * from server rows (teacher portal snapshot or admin GET attendance) and
 * overlays any locally queued offline submissions for today.
 */
object AttendancePrefill {
    fun normalizeStatus(raw: String?): String? = when (raw?.trim()?.lowercase()) {
        "present" -> "Present"
        "absent" -> "Absent"
        "late" -> "Late"
        "leave" -> "Leave"
        else -> null
    }

    fun extractTodayAttendance(
        rows: List<AttendanceDto>,
        todayYmd: String
    ): Map<String, AttendanceDto> {
        if (todayYmd.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, AttendanceDto>()
        for (row in rows) {
            if (!row.date.startsWith(todayYmd)) continue
            if (row.student_id.isBlank() || row.student_id in result) continue
            val normalized = normalizeStatus(row.status) ?: continue
            result[row.student_id] = row.copy(status = normalized)
        }
        return result
    }

    fun mergePendingForDate(
        existing: Map<String, AttendanceDto>,
        pendingPayloads: List<BulkAttendanceRequest>,
        todayYmd: String
    ): Map<String, AttendanceDto> {
        if (todayYmd.isBlank() || pendingPayloads.isEmpty()) return existing
        val merged = LinkedHashMap(existing)
        for (payload in pendingPayloads) {
            if (!payload.date.startsWith(todayYmd)) continue
            for (record in payload.records) {
                if (record.student_id.isBlank()) continue
                val normalized = normalizeStatus(record.status) ?: continue
                merged[record.student_id] = AttendanceDto(
                    student_id = record.student_id,
                    date = todayYmd,
                    status = normalized,
                    notes = record.remarks,
                    remarks = record.remarks
                )
            }
        }
        return merged
    }
}

data class AcademicUiState(
    val isLoading: Boolean = false,
    val students: List<StudentDto> = emptyList(),
    val classes: List<ClassDto> = emptyList(),
    val selectedClassId: String? = null,
    val prefilledAttendance: Map<String, AttendanceDto> = emptyMap(),
    val prefilledCount: Int = 0,
    val hifzLogs: List<HifzLogDto> = emptyList(),
    val kitabLogs: List<KitabLogDto> = emptyList(),
    val statusMessage: String? = null,
    val error: String? = null,
    val pendingAttendanceCount: Int = 0,
    val attendanceSyncError: String? = null,
    val isSyncingAttendance: Boolean = false,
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
    private val attendanceSyncCoordinator: AttendanceSyncCoordinator,
    private val pendingHifzDao: PendingHifzDao,
    private val pendingKitabDao: PendingKitabDao,
    private val sessionManager: SessionManager,
    @ApplicationContext private val appContext: Context,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcademicUiState())
    val uiState: StateFlow<AcademicUiState> = _uiState.asStateFlow()

    private var allStudents: List<StudentDto> = emptyList()
    private var lastAttendanceDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private val role: String? get() = sessionManager.getUser()?.role
    private val isTeacher: Boolean get() = RoleRouter.isTeacher(role)

    init {
        viewModelScope.launch {
            pendingAttendanceDao.countFlow().collect { count ->
                _uiState.value = _uiState.value.copy(pendingAttendanceCount = count)
            }
        }
        viewModelScope.launch {
            sessionManager.attendanceSyncErrorFlow.collect { err ->
                _uiState.value = _uiState.value.copy(attendanceSyncError = err)
            }
        }
    }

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

    private suspend fun loadPendingPayloads(): List<BulkAttendanceRequest> =
        runCatching { pendingAttendanceDao.getAll() }.getOrDefault(emptyList())
            .mapNotNull { entity ->
                runCatching {
                    json.decodeFromString(BulkAttendanceRequest.serializer(), entity.payloadJson)
                }.getOrNull()
            }

    fun loadStudents(
        search: String? = null,
        todayYmd: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    ) {
        lastAttendanceDate = todayYmd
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
            val pendingPayloads = loadPendingPayloads()
            if (isTeacher) {
                // Teacher scope comes from the portal snapshot (own classes'
                // students + today's attendance), never the generic list.
                when (val res = safeApiCall(json) { apiService.getTeacherPortal() }) {
                    is ApiResult.Success -> {
                        allStudents = res.data.students
                        val serverToday = AttendancePrefill.extractTodayAttendance(
                            res.data.attendance, todayYmd
                        )
                        val prefilled = AttendancePrefill.mergePendingForDate(
                            serverToday, pendingPayloads, todayYmd
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            classes = res.data.classes,
                            prefilledAttendance = prefilled,
                            prefilledCount = prefilled.size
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
                    is ApiResult.Error -> {
                        val offlinePrefill = AttendancePrefill.mergePendingForDate(
                            emptyMap(), pendingPayloads, todayYmd
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = res.message,
                            prefilledAttendance = offlinePrefill.ifEmpty { _uiState.value.prefilledAttendance },
                            prefilledCount = offlinePrefill.ifEmpty { _uiState.value.prefilledAttendance }.size
                        )
                    }
                }
            } else {
                // Admin path: page through the generic list instead of a
                // silent first-20 cut-off, plus fetch today's marked rows.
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
                val todayAttendanceRows = (safeApiCall(json) {
                    apiService.getAttendance(date = todayYmd, limit = 500)
                } as? ApiResult.Success)?.data.orEmpty()
                val serverToday = AttendancePrefill.extractTodayAttendance(todayAttendanceRows, todayYmd)
                val prefilled = AttendancePrefill.mergePendingForDate(serverToday, pendingPayloads, todayYmd)
                if (failure != null && collected.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = failure,
                        prefilledAttendance = prefilled,
                        prefilledCount = prefilled.size
                    )
                } else {
                    allStudents = collected
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = failure,
                        prefilledAttendance = prefilled,
                        prefilledCount = prefilled.size
                    )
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
                pendingAttendanceCount = runCatching { pendingAttendanceDao.count() }.getOrDefault(0),
                attendanceSyncError = sessionManager.getLastAttendanceSyncError(),
                pendingHifzCount = runCatching { pendingHifzDao.count() }.getOrDefault(0),
                pendingKitabCount = runCatching { pendingKitabDao.count() }.getOrDefault(0),
                syncError = sessionManager.getLastSyncError()
            )
        }
    }

    fun retryPendingAttendance(onSynced: () -> Unit = {}) {
        if (_uiState.value.isSyncingAttendance) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncingAttendance = true, statusMessage = null)
            val summary = attendanceSyncCoordinator.syncPending()
            _uiState.value = _uiState.value.copy(
                isSyncingAttendance = false,
                statusMessage = if (summary.syncedCount > 0 && summary.lastError == null) {
                    AppStrings.get(R.string.teacher_attendance_sync_success, summary.syncedCount)
                } else _uiState.value.statusMessage
            )
            if (summary.syncedCount > 0) {
                onSynced()
                loadStudents(todayYmd = lastAttendanceDate)
            }
        }
    }

    fun dismissAttendanceSyncError() {
        sessionManager.setLastAttendanceSyncError(null)
    }

    fun submitBulkAttendance(
        date: String,
        records: List<BulkAttendanceRecordDto>,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null, error = null)
            val req = BulkAttendanceRequest(date, records)
            when (val res = safeApiCall(json) { apiService.submitBulkAttendance(req) }) {
                is ApiResult.Success -> {
                    val updatedPrefill = AttendancePrefill.mergePendingForDate(
                        _uiState.value.prefilledAttendance, listOf(req), date
                    )
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        prefilledAttendance = updatedPrefill,
                        prefilledCount = updatedPrefill.size,
                        statusMessage = AppStrings.get(R.string.misc_attendance_saved_server, res.data.savedCount)
                    )
                    onSaved()
                }
                is ApiResult.Error -> {
                    if (QueuePolicy.shouldQueue(res.isNetworkError)) {
                        // Only a transport failure goes to the offline queue;
                        // a server rejection (4xx/5xx) is shown, not queued.
                        pendingAttendanceDao.insert(
                            PendingAttendanceEntity(date = date, payloadJson = json.encodeToString(req))
                        )
                        enqueueSync("sync_attendance", AttendanceSyncWorker::class.java)
                        val updatedPrefill = AttendancePrefill.mergePendingForDate(
                            _uiState.value.prefilledAttendance, listOf(req), date
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            prefilledAttendance = updatedPrefill,
                            prefilledCount = updatedPrefill.size,
                            statusMessage = AppStrings.get(R.string.misc_saved_offline_sync)
                        )
                        onSaved()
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
