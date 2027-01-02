package com.qawmierp.apk.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.DashboardDto
import com.qawmierp.apk.core.network.dto.UniversalSearchDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.isWithinLoadTtl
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

data class DashboardUiState(
    val isLoading: Boolean = true,
    val dashboard: DashboardDto? = null,
    val searchResults: UniversalSearchDto? = null,
    val error: String? = null,
    val madrasaName: String = AppStrings.get(R.string.dash_your_madrasa),
    val madrasaLogoUrl: String? = null,
    val madrasaAddress: String? = null,
    val userFullName: String = AppStrings.get(R.string.dash_muhtamim),
    val userRole: String = "",
    val unreadCount: Int = 0
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val portalCacheDao: PortalCacheDao,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            madrasaName = sessionManager.getMadrasa()?.name ?: AppStrings.get(R.string.dash_your_madrasa),
            madrasaLogoUrl = sessionManager.getMadrasa()?.logo_url,
            madrasaAddress = sessionManager.getMadrasa()?.address,
            userFullName = sessionManager.getUser()?.full_name?.takeIf { it.isNotBlank() } ?: AppStrings.get(R.string.dash_muhtamim),
            userRole = sessionManager.getUser()?.role ?: ""
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    private var dashboardLoadedAtMs: Long = 0L

    fun refreshUnreadCount() {
        viewModelScope.launch {
            val res = safeApiCall(json) { apiService.getNotifications(limit = 1) }
            if (res is ApiResult.Success) {
                _uiState.value = _uiState.value.copy(
                    unreadCount = res.meta?.unread_count ?: 0
                )
            }
        }
    }

    fun loadDashboard(forceRefresh: Boolean = false) {
        refreshUnreadCount()
        // TTL: dashboard already shown and loaded <60s ago -> no network.
        if (!forceRefresh && _uiState.value.dashboard != null &&
            isWithinLoadTtl(dashboardLoadedAtMs, System.currentTimeMillis())
        ) return
        viewModelScope.launch {
            val cacheKey = "admin_dashboard_${sessionManager.cacheScope()}"
            val cachedEntity = portalCacheDao.get(cacheKey)
            val cached = cachedEntity?.let {
                runCatching { json.decodeFromString<DashboardDto>(it.payloadJson) }.getOrNull()
            }
            // Cache-first: show the cached dashboard immediately, refresh
            // behind it; an error only surfaces when nothing is shown.
            if (cached != null && _uiState.value.dashboard == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = true, dashboard = cached, error = null
                )
            } else {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            }
            if (!forceRefresh && cached != null && cachedEntity != null &&
                isWithinLoadTtl(cachedEntity.updatedAt, System.currentTimeMillis())
            ) {
                dashboardLoadedAtMs = cachedEntity.updatedAt
                _uiState.value = _uiState.value.copy(isLoading = false)
                return@launch
            }
            when (val result = safeApiCall(json) { apiService.getDashboard() }) {
                is ApiResult.Success -> {
                    portalCacheDao.upsert(
                        PortalCacheEntity(cacheKey, json.encodeToString(result.data))
                    )
                    dashboardLoadedAtMs = System.currentTimeMillis()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        dashboard = result.data
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = if (_uiState.value.dashboard == null) result.message else null
                    )
                }
            }
        }
    }

    fun search(query: String) {
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(searchResults = null)
            return
        }
        viewModelScope.launch {
            when (val result = safeApiCall(json) { apiService.search(query.trim()) }) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(searchResults = result.data)
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(error = result.message)
            }
        }
    }
}
