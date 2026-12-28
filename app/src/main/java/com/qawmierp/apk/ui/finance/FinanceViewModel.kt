package com.qawmierp.apk.ui.finance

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

data class FinanceUiState(
    val isLoading: Boolean = false,
    val expenses: List<ExpenseDto> = emptyList(),
    val funds: List<FundDto> = emptyList(),
    val donors: List<DonorDto> = emptyList(),
    val donations: List<DonationDto> = emptyList(),
    val fundraising: List<FundraisingDto> = emptyList(),
    val statusMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val api: Phase2ApiService,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinanceUiState())
    val uiState: StateFlow<FinanceUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val expensesRes = safeApiCall(json) { api.getExpenses() }
            val expenses = (expensesRes as? ApiResult.Success)?.data ?: emptyList()
            val fundsRes = safeApiCall(json) { api.getFunds() }
            val funds = (fundsRes as? ApiResult.Success)?.data ?: emptyList()
            val donorsRes = safeApiCall(json) { api.getDonors() }
            val donors = (donorsRes as? ApiResult.Success)?.data ?: emptyList()
            val donationsRes = safeApiCall(json) { api.getDonations() }
            val donations = (donationsRes as? ApiResult.Success)?.data ?: emptyList()
            val fundraisingRes = safeApiCall(json) { api.getFundraising() }
            val fundraising = (fundraisingRes as? ApiResult.Success)?.data ?: emptyList()

            val loadErrors = listOfNotNull(expensesRes, fundsRes, donorsRes, donationsRes, fundraisingRes).filterIsInstance<ApiResult.Error>()
            _uiState.value = FinanceUiState(
                isLoading = false,
                error = if (loadErrors.isEmpty()) null else AppStrings.get(R.string.misc_some_data_load_failed, loadErrors.first().message),
                expenses = expenses,
                funds = funds,
                donors = donors,
                donations = donations,
                fundraising = fundraising
            )
        }
    }

    fun addExpense(title: String, amount: Double, date: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null)
            when (val res = safeApiCall(json) { api.createExpense(CreateExpenseRequest(title, "general", amount, date)) }) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(statusMessage = AppStrings.get(R.string.misc_expense_entry_saved))
                    loadAll()
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(isLoading = false, statusMessage = res.message)
            }
        }
    }

    fun addDonation(donorName: String, amount: Double, date: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null)
            when (val res = safeApiCall(json) { api.createDonation(CreateDonationRequest(donorName, amount, date)) }) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(statusMessage = AppStrings.get(R.string.misc_donation_receipt_saved))
                    loadAll()
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(isLoading = false, statusMessage = res.message)
            }
        }
    }
}
