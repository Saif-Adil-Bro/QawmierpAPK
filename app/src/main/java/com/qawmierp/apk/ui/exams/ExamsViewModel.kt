package com.qawmierp.apk.ui.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.Phase2ApiService
import com.qawmierp.apk.core.network.dto.*
import com.qawmierp.apk.core.network.safeApiCall
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class ExamsUiState(
    val isLoading: Boolean = false,
    val exams: List<ExamDto> = emptyList(),
    val results: List<ExamResultDto> = emptyList(),
    val routines: List<ExamRoutineDto> = emptyList(),
    val leaves: List<LeaveDto> = emptyList(),
    val holidays: List<HolidayDto> = emptyList(),
    val admissions: List<AdmissionDto> = emptyList(),
    val statusMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class ExamsViewModel @Inject constructor(
    private val api: Phase2ApiService,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExamsUiState())
    val uiState: StateFlow<ExamsUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val examsRes = safeApiCall(json) { api.getExams() }
            val exams = (examsRes as? ApiResult.Success)?.data ?: emptyList()
            val resultsRes = safeApiCall(json) { api.getExamResults() }
            val results = (resultsRes as? ApiResult.Success)?.data ?: emptyList()
            val routinesRes = safeApiCall(json) { api.getExamRoutines() }
            val routines = (routinesRes as? ApiResult.Success)?.data ?: emptyList()
            val leavesRes = safeApiCall(json) { api.getLeaves() }
            val leaves = (leavesRes as? ApiResult.Success)?.data ?: emptyList()
            val holidaysRes = safeApiCall(json) { api.getHolidays() }
            val holidays = (holidaysRes as? ApiResult.Success)?.data ?: emptyList()
            val admissionsRes = safeApiCall(json) { api.getAdmissions() }
            val admissions = (admissionsRes as? ApiResult.Success)?.data ?: emptyList()

            val loadErrors = listOfNotNull(examsRes, resultsRes, routinesRes, leavesRes, holidaysRes, admissionsRes).filterIsInstance<ApiResult.Error>()
            _uiState.value = ExamsUiState(
                isLoading = false,
                error = if (loadErrors.isEmpty()) null else AppStrings.get(R.string.misc_some_data_load_failed, loadErrors.first().message),
                exams = exams,
                results = results,
                routines = routines,
                leaves = leaves,
                holidays = holidays,
                admissions = admissions
            )
        }
    }

    fun applyLeave(reason: String, startDate: String, endDate: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null)
            when (val res = safeApiCall(json) { api.createLeave(CreateLeaveRequest(reason, startDate, endDate)) }) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(statusMessage = AppStrings.get(R.string.misc_leave_application_submitted))
                    loadAll()
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, statusMessage = res.message)
                }
            }
        }
    }
}
