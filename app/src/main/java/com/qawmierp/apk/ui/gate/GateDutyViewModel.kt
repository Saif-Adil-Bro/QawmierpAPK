package com.qawmierp.apk.ui.gate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.GateApiService
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.AuthorizedPickupDto
import com.qawmierp.apk.core.network.dto.CreateGatePassRequest
import com.qawmierp.apk.core.network.dto.GatePassCheckoutRequest
import com.qawmierp.apk.core.network.dto.GatePassDto
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.core.network.dto.sortGatePassesWaitingFirst
import com.qawmierp.apk.core.network.safeApiCall
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class GateDutyUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val passes: List<GatePassDto> = emptyList(),
    /** Teacher's own roster only (portal snapshot); never the full school. */
    val students: List<StudentDto> = emptyList(),
    val selectedStudentId: String? = null,
    val pickups: List<AuthorizedPickupDto> = emptyList(),
    val pickupsLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

/**
 * Batch 23B gate duty. Child-safety rules baked in:
 * - No offline queue: every action is a live call; offline is an error.
 * - No auto-retry on checkout: wrong codes count toward server lockout.
 * - Server messages are surfaced verbatim (rejects, lockout, scope).
 * - No override / free-text pickup: generate only from authorized list.
 */
@HiltViewModel
class GateDutyViewModel @Inject constructor(
    private val api: GateApiService,
    private val portalApi: QawmiApiService,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(GateDutyUiState())
    val state: StateFlow<GateDutyUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val listRes = safeApiCall(json) { api.getTodayGatePasses() }
            val portalRes = safeApiCall(json) { portalApi.getTeacherPortal() }
            val students = (portalRes as? ApiResult.Success)?.data?.students
                ?: _state.value.students
            _state.value = when (listRes) {
                is ApiResult.Success -> _state.value.copy(
                    isLoading = false,
                    passes = sortGatePassesWaitingFirst(listRes.data),
                    students = students,
                    error = null
                )
                is ApiResult.Error -> _state.value.copy(
                    isLoading = false, students = students, error = listRes.message
                )
            }
        }
    }

    fun selectStudent(studentId: String) {
        _state.value = _state.value.copy(
            selectedStudentId = studentId, pickups = emptyList(),
            pickupsLoading = true, error = null, message = null
        )
        viewModelScope.launch {
            val res = safeApiCall(json) { api.getAuthorizedPickups(studentId) }
            // A slower earlier request must not overwrite a newer selection.
            if (_state.value.selectedStudentId != studentId) return@launch
            _state.value = when (res) {
                is ApiResult.Success -> _state.value.copy(
                    pickupsLoading = false, pickups = res.data.authorized_pickups
                )
                is ApiResult.Error -> _state.value.copy(
                    pickupsLoading = false, error = res.message
                )
            }
        }
    }

    fun generate(authorizedPickupId: String) {
        val studentId = _state.value.selectedStudentId
        if (studentId.isNullOrBlank() || authorizedPickupId.isBlank()) {
            _state.value = _state.value.copy(
                error = AppStrings.get(R.string.misc_select_student_and_guardian), message = null
            )
            return
        }
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, message = null)
            val res = safeApiCall(json) {
                api.createGatePass(CreateGatePassRequest(studentId, authorizedPickupId))
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSaving = false, message = AppStrings.get(R.string.misc_gate_pass_created)
                    )
                    load()
                }
                // Server reject (e.g. UNAUTHORIZED_PICKUP) shown verbatim.
                is ApiResult.Error -> _state.value =
                    _state.value.copy(isSaving = false, error = res.message)
            }
        }
    }

    /** Single live attempt only — the caller confirms before invoking. */
    fun checkout(passCode: String) {
        val code = passCode.trim()
        if (code.isBlank()) {
            _state.value = _state.value.copy(error = AppStrings.get(R.string.misc_enter_pass_code), message = null)
            return
        }
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, message = null)
            val res = safeApiCall(json) {
                api.checkoutGatePass(GatePassCheckoutRequest(code))
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        message = res.message ?: AppStrings.get(R.string.misc_gate_pass_checkout_done)
                    )
                    load()
                }
                // Lockout / wrong-code message from the server, verbatim.
                // No retry loop: another attempt is the teacher's decision.
                is ApiResult.Error -> _state.value =
                    _state.value.copy(isSaving = false, error = res.message)
            }
        }
    }
}
