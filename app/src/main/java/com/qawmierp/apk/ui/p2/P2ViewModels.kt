package com.qawmierp.apk.ui.p2

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.P2ApiService
import com.qawmierp.apk.core.network.Phase2ApiService
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.*
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject

// ---------------------------------------------------------------- assignments

data class AssignmentsUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val items: List<AssignmentDto> = emptyList(),
    val classes: List<ClassDto> = emptyList(),
    val students: List<StudentDto> = emptyList(),
    val subjectNames: List<String> = emptyList(),
    val error: String? = null,
    val notice: String? = null,
    val message: String? = null
)

@HiltViewModel
class AssignmentsViewModel @Inject constructor(
    private val api: P2ApiService,
    private val portalApi: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(AssignmentsUiState())
    val state: StateFlow<AssignmentsUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, notice = null)
            val isTeacher = RoleRouter.isTeacher(sessionManager.getUser()?.role)
            val listRes = safeApiCall(json) { api.getAssignments() }
            val portalRes = safeApiCall(json) { portalApi.getTeacherPortal() }
            val portal = (portalRes as? ApiResult.Success)?.data

            var classes = portal?.classes ?: emptyList()
            var subjectNames = portal?.assigned_subjects?.map { it.displayName }
                ?.filter { it.isNotBlank() }?.distinct() ?: emptyList()
            if (!isTeacher && classes.isEmpty()) {
                (safeApiCall(json) { api.getClasses() } as? ApiResult.Success)
                    ?.let { classes = it.data }
            }
            if (!isTeacher && subjectNames.isEmpty()) {
                (safeApiCall(json) { api.getSubjects() } as? ApiResult.Success)
                    ?.let { subjectNames = it.data.map { s -> s.name }.filter { n -> n.isNotBlank() } }
            }

            _state.value = when {
                listRes is ApiResult.Success -> _state.value.copy(
                    isLoading = false, items = listRes.data, classes = classes,
                    students = portal?.students ?: emptyList(),
                    subjectNames = subjectNames, error = null, notice = null
                )
                // Teacher tokens are denied on the generic route by design;
                // the portal snapshot still carries their assignments. Show
                // that list plus the server message, never a fake empty.
                listRes is ApiResult.Error && portal != null -> _state.value.copy(
                    isLoading = false, items = portal.assignments, classes = classes,
                    students = portal.students, subjectNames = subjectNames,
                    error = null, notice = listRes.message
                )
                listRes is ApiResult.Error -> _state.value.copy(
                    isLoading = false, classes = classes,
                    students = portal?.students ?: emptyList(),
                    subjectNames = subjectNames, error = listRes.message
                )
                else -> _state.value.copy(isLoading = false)
            }
        }
    }

    fun save(editingId: String?, request: AssignmentRequest) {
        val validation = when {
            request.title.isBlank() -> AppStrings.get(R.string.p2_error_enter_title)
            request.class_id.isBlank() -> AppStrings.get(R.string.p2_error_select_class)
            request.target_type == "STUDENT" && request.student_id.isNullOrBlank() ->
                AppStrings.get(R.string.p2_error_select_student)
            !request.due_date.isNullOrBlank() && !request.assigned_date.isNullOrBlank() &&
                request.due_date < request.assigned_date ->
                AppStrings.get(R.string.p2_error_due_before_assigned)
            else -> null
        }
        if (validation != null) {
            _state.value = _state.value.copy(error = validation, message = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, message = null)
            val res = safeApiCall(json) {
                if (editingId == null) api.createAssignment(request)
                else api.updateAssignment(editingId, request)
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        message = if (editingId == null) AppStrings.get(R.string.p2_assignment_created)
                        else AppStrings.get(R.string.p2_assignment_updated)
                    )
                    load()
                }
                is ApiResult.Error -> _state.value =
                    _state.value.copy(isSaving = false, error = res.message)
            }
        }
    }
}

// ------------------------------------------------------------------- syllabus

data class SyllabusUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val items: List<SyllabusDto> = emptyList(),
    val classes: List<ClassDto> = emptyList(),
    val subjects: List<SubjectDto> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class SyllabusViewModel @Inject constructor(
    private val api: P2ApiService,
    private val portalApi: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(SyllabusUiState())
    val state: StateFlow<SyllabusUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val isTeacher = RoleRouter.isTeacher(sessionManager.getUser()?.role)
            val listRes = safeApiCall(json) { api.getSyllabuses() }
            val portal = (safeApiCall(json) { portalApi.getTeacherPortal() }
                as? ApiResult.Success)?.data
            var classes = portal?.classes ?: emptyList()
            if (!isTeacher && classes.isEmpty()) {
                (safeApiCall(json) { api.getClasses() } as? ApiResult.Success)
                    ?.let { classes = it.data }
            }
            var subjects = portal?.assigned_subjects
                ?.map { SubjectDto(id = it.id, name = it.displayName) }
                ?.filter { it.name.isNotBlank() } ?: emptyList()
            if (!isTeacher && subjects.isEmpty()) {
                (safeApiCall(json) { api.getSubjects() } as? ApiResult.Success)
                    ?.let { subjects = it.data }
            }
            _state.value = when (listRes) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, items = listRes.data,
                    classes = classes, subjects = subjects, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, classes = classes, subjects = subjects,
                    error = listRes.message
                )
            }
        }
    }

    fun save(editingId: String?, request: SyllabusRequest) {
        val validation = when {
            request.title.isBlank() -> AppStrings.get(R.string.p2_error_enter_syllabus_title)
            !request.start_date.isNullOrBlank() && !request.end_date.isNullOrBlank() &&
                request.end_date < request.start_date ->
                AppStrings.get(R.string.p2_error_end_before_start)
            else -> null
        }
        if (validation != null) {
            _state.value = _state.value.copy(error = validation, message = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, message = null)
            val res = safeApiCall(json) {
                if (editingId == null) api.createSyllabus(request)
                else api.updateSyllabus(editingId, request)
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        message = if (editingId == null) AppStrings.get(R.string.p2_syllabus_created)
                        else AppStrings.get(R.string.p2_syllabus_updated)
                    )
                    load()
                }
                is ApiResult.Error -> _state.value =
                    _state.value.copy(isSaving = false, error = res.message)
            }
        }
    }
}

// ---------------------------------------------------------------------- marks

data class MarksUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val exams: List<ExamDto> = emptyList(),
    val students: List<StudentDto> = emptyList(),
    val examSubjects: List<ExamSubjectDto> = emptyList(),
    val results: List<ExamResultDto> = emptyList(),
    val error: String? = null,
    val notice: String? = null,
    val message: String? = null
)

@HiltViewModel
class MarksViewModel @Inject constructor(
    private val api: P2ApiService,
    private val phase2Api: Phase2ApiService,
    private val portalApi: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(MarksUiState())
    val state: StateFlow<MarksUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, notice = null)
            val isTeacher = RoleRouter.isTeacher(sessionManager.getUser()?.role)
            // Teacher tokens cannot read the generic exams/students routes;
            // the teacher portal snapshot carries exams, exam subjects and
            // their roster. Admin callers fall back to the generic routes.
            val portal = (safeApiCall(json) { portalApi.getTeacherPortal() }
                as? ApiResult.Success)?.data
            var exams = portal?.exams?.mapNotNull {
                runCatching { json.decodeFromJsonElement<ExamDto>(it) }.getOrNull()
            }?.filter { it.id.isNotBlank() } ?: emptyList()
            var students = portal?.students ?: emptyList()
            val examSubjects = portal?.exam_subjects?.mapNotNull {
                runCatching { json.decodeFromJsonElement<ExamSubjectDto>(it) }.getOrNull()
            }?.filter { it.subject_name.isNotBlank() } ?: emptyList()
            if (!isTeacher && exams.isEmpty()) {
                (safeApiCall(json) { phase2Api.getExams(limit = 50) }
                    as? ApiResult.Success)?.let { exams = it.data }
            }
            if (!isTeacher && students.isEmpty()) {
                (safeApiCall(json) { portalApi.getStudents(limit = 100) }
                    as? ApiResult.Success)?.let { students = it.data }
            }
            val resultsRes = safeApiCall(json) { phase2Api.getExamResults(limit = 100) }
            _state.value = when (resultsRes) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, exams = exams, students = students,
                    examSubjects = examSubjects, results = resultsRes.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, exams = exams, students = students,
                    examSubjects = examSubjects, error = resultsRes.message
                )
            }
        }
    }

    fun save(
        editingId: String?,
        request: CreateExamResultRequest,
        onSaved: () -> Unit = {}
    ) {
        val validation = when {
            request.exam_id.isBlank() -> AppStrings.get(R.string.p2_error_select_exam)
            request.student_id.isBlank() -> AppStrings.get(R.string.p2_error_select_student)
            request.subject_name.isBlank() -> AppStrings.get(R.string.p2_error_select_or_enter_subject)
            request.total_marks <= 0 -> AppStrings.get(R.string.p2_error_total_marks_positive)
            request.marks_obtained < 0 || request.marks_obtained > request.total_marks ->
                AppStrings.get(R.string.p2_error_marks_within_total)
            else -> null
        }
        if (validation != null) {
            _state.value = _state.value.copy(error = validation, message = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, message = null)
            val res = safeApiCall(json) {
                if (editingId == null) api.createExamResult(request)
                else api.updateExamResult(
                    editingId,
                    UpdateExamResultRequest(
                        marks_obtained = request.marks_obtained,
                        total_marks = request.total_marks,
                        remarks = request.remarks
                    )
                )
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        message = if (editingId == null) AppStrings.get(R.string.p2_marks_entered)
                        else AppStrings.get(R.string.p2_marks_updated)
                    )
                    onSaved()
                    load()
                }
                is ApiResult.Error -> _state.value =
                    _state.value.copy(isSaving = false, error = res.message)
            }
        }
    }
}

// ------------------------------------------------------------ guardian feedback

data class GuardianFeedbackUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val children: List<StudentDto> = emptyList(),
    val selectedStudentId: String? = null,
    val items: List<ParentFeedbackDto> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class GuardianFeedbackViewModel @Inject constructor(
    private val api: P2ApiService,
    private val portalApi: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(GuardianFeedbackUiState())
    val state: StateFlow<GuardianFeedbackUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val portalRes = safeApiCall(json) {
                portalApi.getStudentPortal(sessionManager.getSelectedStudentId())
            }
            val portal = (portalRes as? ApiResult.Success)?.data
            val children = portal?.students ?: emptyList()
            val selected = portal?.active_student?.id
                ?: sessionManager.getSelectedStudentId()
                ?: children.firstOrNull()?.id
            selected?.let { sessionManager.setSelectedStudentId(it) }
            val listRes = safeApiCall(json) { api.getParentFeedback() }
            _state.value = when {
                listRes is ApiResult.Success -> _state.value.copy(
                    isLoading = false, children = children,
                    selectedStudentId = selected, items = listRes.data, error = null
                )
                listRes is ApiResult.Error -> _state.value.copy(
                    isLoading = false, children = children,
                    selectedStudentId = selected, error = listRes.message
                )
                else -> _state.value.copy(isLoading = false)
            }
        }
    }

    /** Selected-child change reloads, so feedback never mixes children. */
    fun selectChild(studentId: String) {
        sessionManager.setSelectedStudentId(studentId)
        _state.value = _state.value.copy(selectedStudentId = studentId)
        load()
    }

    fun submit(subject: String, description: String, actionType: String, urgency: String) {
        val studentId = _state.value.selectedStudentId
        val validation = when {
            studentId.isNullOrBlank() -> AppStrings.get(R.string.p2_error_select_student)
            subject.isBlank() -> AppStrings.get(R.string.p2_error_enter_subject)
            description.isBlank() -> AppStrings.get(R.string.p2_error_enter_details)
            else -> null
        }
        if (validation != null || studentId.isNullOrBlank()) {
            _state.value = _state.value.copy(error = validation, message = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, message = null)
            // Only fixture request keys; guardian identity is server-derived.
            val res = safeApiCall(json) {
                api.createParentFeedback(
                    CreateParentFeedbackRequest(
                        student_id = studentId,
                        subject = subject.trim(),
                        description = description.trim(),
                        action_type = actionType,
                        urgency = urgency
                    )
                )
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSaving = false, message = AppStrings.get(R.string.p2_application_submitted)
                    )
                    load()
                }
                is ApiResult.Error -> _state.value =
                    _state.value.copy(isSaving = false, error = res.message)
            }
        }
    }
}

// ----------------------------------------------------------- guardian documents

data class GuardianDocumentsUiState(
    val isLoading: Boolean = false,
    /** Madrasa identity (name/address/logo) from the portal snapshot. */
    val madrasa: MadrasaDto? = null,
    val children: List<StudentDto> = emptyList(),
    val selectedStudentId: String? = null,
    val cards: List<IdCardDto> = emptyList(),
    val certificates: List<CertificateDto> = emptyList(),
    /** API base; its origin is the QR verification host (web parity). */
    val baseUrl: String = "",
    val error: String? = null
)

@HiltViewModel
class GuardianDocumentsViewModel @Inject constructor(
    private val api: P2ApiService,
    private val portalApi: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(GuardianDocumentsUiState())
    val state: StateFlow<GuardianDocumentsUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val portal = (safeApiCall(json) {
                portalApi.getStudentPortal(sessionManager.getSelectedStudentId())
            } as? ApiResult.Success)?.data
            // Portal madrasa also repairs a session saved with a blank
            // logo; fall back to the session identity if portal failed.
            val madrasa = sessionManager.updateMadrasaFromPortal(portal?.madrasa)
                ?: sessionManager.getMadrasa()
            val children = portal?.students ?: emptyList()
            val selected = portal?.active_student?.id
                ?: sessionManager.getSelectedStudentId()
                ?: children.firstOrNull()?.id
            selected?.let { sessionManager.setSelectedStudentId(it) }

            val cardsRes = safeApiCall(json) { api.getIdCards(studentId = selected) }
            val certsRes = safeApiCall(json) { api.getCertificates() }
            val errors = listOfNotNull(
                (cardsRes as? ApiResult.Error)?.message,
                (certsRes as? ApiResult.Error)?.message
            )
            _state.value = _state.value.copy(
                isLoading = false,
                madrasa = madrasa,
                children = children,
                selectedStudentId = selected,
                cards = (cardsRes as? ApiResult.Success)?.data ?: emptyList(),
                // Server already scopes to linked children; narrow to the
                // selected child for display.
                certificates = ((certsRes as? ApiResult.Success)?.data ?: emptyList())
                    .filter { selected == null || it.student_id == selected },
                baseUrl = sessionManager.getBaseUrl(),
                error = errors.firstOrNull()
            )
        }
    }

    fun selectChild(studentId: String) {
        sessionManager.setSelectedStudentId(studentId)
        _state.value = _state.value.copy(selectedStudentId = studentId)
        load()
    }
}

// --------------------------------------------------------------------- noorani

data class NooraniUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val students: List<StudentDto> = emptyList(),
    val curriculum: NooraniCurriculumDto = NooraniCurriculumDto(),
    val progressMap: Map<String, NooraniProgressDto> = emptyMap(),
    val selectedStudentId: String? = null,
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class NooraniViewModel @Inject constructor(
    private val api: P2ApiService,
    private val portalApi: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(NooraniUiState())
    val state: StateFlow<NooraniUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val isTeacher = RoleRouter.isTeacher(sessionManager.getUser()?.role)
            val res = safeApiCall(json) { api.getNoorani() }
            val portal = (safeApiCall(json) { portalApi.getTeacherPortal() }
                as? ApiResult.Success)?.data
            var students = portal?.students ?: emptyList()
            if (!isTeacher && students.isEmpty()) {
                (safeApiCall(json) { portalApi.getStudents(limit = 100) }
                    as? ApiResult.Success)?.let { students = it.data }
            }
            _state.value = when (res) {
                is ApiResult.Success -> {
                    val mergedMap = LinkedHashMap(res.data.progress_map)
                    res.data.progress?.let { single ->
                        val sid = single.resolvedStudentId ?: _state.value.selectedStudentId
                        if (!sid.isNullOrBlank() && sid !in mergedMap) {
                            mergedMap[sid] = single
                        }
                    }
                    _state.value.copy(
                        isLoading = false, students = students,
                        curriculum = res.data.curriculum,
                        progressMap = mergedMap,
                        selectedStudentId = _state.value.selectedStudentId
                            ?: students.firstOrNull()?.id,
                        error = null
                    )
                }
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, students = students, error = res.message
                )
            }
        }
    }

    fun selectStudent(studentId: String) {
        _state.value = _state.value.copy(selectedStudentId = studentId, message = null)
    }

    fun save(request: NooraniProgressRequest) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, message = null)
            when (val res = safeApiCall(json) { api.saveNooraniProgress(request) }) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSaving = false, message = AppStrings.get(R.string.p2_noorani_progress_saved)
                    )
                    load()
                }
                is ApiResult.Error -> _state.value =
                    _state.value.copy(isSaving = false, error = res.message)
            }
        }
    }
}

// -------------------------------------------------------------- admin read-only

data class AdminReadUiState<T>(
    val isLoading: Boolean = false,
    val items: List<T> = emptyList(),
    val detail: T? = null,
    val detailId: String? = null,
    val error: String? = null
)

@HiltViewModel
class AdminStaffViewModel @Inject constructor(
    private val api: P2ApiService,
    private val json: Json
) : ViewModel() {
    private val _state = MutableStateFlow(AdminReadUiState<StaffDto>())
    val state: StateFlow<AdminReadUiState<StaffDto>> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            _state.value = when (val res = safeApiCall(json) { api.getStaff() }) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, items = res.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, error = res.message
                )
            }
        }
    }

    fun toggleDetail(id: String) {
        if (_state.value.detailId == id) {
            _state.value = _state.value.copy(detail = null, detailId = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, detailId = id)
            _state.value = when (val res = safeApiCall(json) { api.getStaffDetail(id) }) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, detail = res.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, detail = null, error = res.message
                )
            }
        }
    }
}

@HiltViewModel
class AdminSessionsViewModel @Inject constructor(
    private val api: P2ApiService,
    private val json: Json
) : ViewModel() {
    private val _state = MutableStateFlow(AdminReadUiState<SessionDto>())
    val state: StateFlow<AdminReadUiState<SessionDto>> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            _state.value = when (val res = safeApiCall(json) { api.getSessions() }) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, items = res.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, error = res.message
                )
            }
        }
    }

    fun toggleDetail(id: String) {
        if (_state.value.detailId == id) {
            _state.value = _state.value.copy(detail = null, detailId = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, detailId = id)
            _state.value = when (val res = safeApiCall(json) { api.getSessionDetail(id) }) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, detail = res.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, detail = null, error = res.message
                )
            }
        }
    }
}

@HiltViewModel
class AdminFeeStructuresViewModel @Inject constructor(
    private val api: P2ApiService,
    private val json: Json
) : ViewModel() {
    private val _state = MutableStateFlow(AdminReadUiState<FeeStructureDto>())
    val state: StateFlow<AdminReadUiState<FeeStructureDto>> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            _state.value = when (val res = safeApiCall(json) { api.getFeeStructures() }) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, items = res.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, error = res.message
                )
            }
        }
    }

    fun toggleDetail(id: String) {
        if (_state.value.detailId == id) {
            _state.value = _state.value.copy(detail = null, detailId = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, detailId = id)
            _state.value = when (val res = safeApiCall(json) { api.getFeeStructureDetail(id) }) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, detail = res.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, detail = null, error = res.message
                )
            }
        }
    }
}

@HiltViewModel
class AdminFeeWaiversViewModel @Inject constructor(
    private val api: P2ApiService,
    private val json: Json
) : ViewModel() {
    private val _state = MutableStateFlow(AdminReadUiState<FeeWaiverDto>())
    val state: StateFlow<AdminReadUiState<FeeWaiverDto>> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            _state.value = when (val res = safeApiCall(json) { api.getFeeWaivers() }) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false, items = res.data, error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, error = res.message
                )
            }
        }
    }
}
