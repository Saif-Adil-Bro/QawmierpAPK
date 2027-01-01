package com.qawmierp.apk.ui.operations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.Phase3ApiService
import com.qawmierp.apk.core.network.dto.*
import com.qawmierp.apk.core.network.safeApiCall
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class OperationsUiState(
    val isLoading: Boolean = false,
    val meals: List<BoardingMealDto> = emptyList(),
    val bazar: List<BoardingBazarDto> = emptyList(),
    val books: List<LibraryBookDto> = emptyList(),
    val bookIssues: List<BookIssueDto> = emptyList(),
    val inventory: List<InventoryItemDto> = emptyList(),
    val transport: List<TransportDto> = emptyList(),
    val notices: List<NoticeDto> = emptyList(),
    val smsLogs: List<SmsLogDto> = emptyList(),
    val badges: List<TarbiyahBadgeDto> = emptyList(),
    val childSafety: List<ChildSafetyDto> = emptyList(),
    val biometricDevices: List<BiometricDeviceDto> = emptyList(),
    val auditLogs: List<AuditLogDto> = emptyList(),
    val statusMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class OperationsViewModel @Inject constructor(
    private val api: Phase3ApiService,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(OperationsUiState())
    val uiState: StateFlow<OperationsUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val mealsRes = safeApiCall(json) { api.getBoardingMeals() }
            val meals = (mealsRes as? ApiResult.Success)?.data ?: emptyList()
            val bazarRes = safeApiCall(json) { api.getBoardingBazar() }
            val bazar = (bazarRes as? ApiResult.Success)?.data ?: emptyList()
            val booksRes = safeApiCall(json) { api.getLibraryBooks() }
            val books = (booksRes as? ApiResult.Success)?.data ?: emptyList()
            val issuesRes = safeApiCall(json) { api.getBookIssues() }
            val issues = (issuesRes as? ApiResult.Success)?.data ?: emptyList()
            val inventoryRes = safeApiCall(json) { api.getInventory() }
            val inventory = (inventoryRes as? ApiResult.Success)?.data ?: emptyList()
            val transportRes = safeApiCall(json) { api.getTransport() }
            val transport = (transportRes as? ApiResult.Success)?.data ?: emptyList()
            val noticesRes = safeApiCall(json) { api.getNotices() }
            val notices = (noticesRes as? ApiResult.Success)?.data ?: emptyList()
            val smsLogsRes = safeApiCall(json) { api.getSmsLogs() }
            val smsLogs = (smsLogsRes as? ApiResult.Success)?.data ?: emptyList()
            val badgesRes = safeApiCall(json) { api.getTarbiyahBadges() }
            val badges = (badgesRes as? ApiResult.Success)?.data ?: emptyList()
            val safetyRes = safeApiCall(json) { api.getChildSafety() }
            val safety = (safetyRes as? ApiResult.Success)?.data ?: emptyList()
            val biometricRes = safeApiCall(json) { api.getBiometricDevices() }
            val biometric = (biometricRes as? ApiResult.Success)?.data ?: emptyList()
            val auditRes = safeApiCall(json) { api.getAuditLogs() }
            val audit = (auditRes as? ApiResult.Success)?.data ?: emptyList()

            val loadErrors = listOfNotNull(mealsRes, bazarRes, booksRes, issuesRes, inventoryRes, transportRes, noticesRes, smsLogsRes, badgesRes, safetyRes, biometricRes, auditRes).filterIsInstance<ApiResult.Error>()
            _uiState.value = OperationsUiState(
                isLoading = false,
                error = if (loadErrors.isEmpty()) null else AppStrings.get(R.string.misc_some_data_load_failed, loadErrors.first().message),
                meals = meals,
                bazar = bazar,
                books = books,
                bookIssues = issues,
                inventory = inventory,
                transport = transport,
                notices = notices,
                smsLogs = smsLogs,
                badges = badges,
                childSafety = safety,
                biometricDevices = biometric,
                auditLogs = audit
            )
        }
    }

    fun publishNotice(title: String, content: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null)
            when (val res = safeApiCall(json) { api.createNotice(CreateNoticeRequest(title, content)) }) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(statusMessage = AppStrings.get(R.string.misc_notice_published))
                    loadAll()
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(isLoading = false, statusMessage = res.message)
            }
        }
    }
}
