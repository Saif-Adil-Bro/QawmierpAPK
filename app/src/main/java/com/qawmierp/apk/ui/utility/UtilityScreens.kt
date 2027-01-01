package com.qawmierp.apk.ui.utility

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.ui.components.ListSkeleton
import com.qawmierp.apk.ui.components.QawmiTopBar
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.ChangePasswordRequest
import com.qawmierp.apk.core.network.dto.FeeInvoiceDto
import com.qawmierp.apk.core.network.dto.MarkNotificationRequest
import com.qawmierp.apk.core.network.dto.NotificationDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.PendingAttendanceDao
import com.qawmierp.apk.core.storage.PendingHifzDao
import com.qawmierp.apk.core.storage.PendingKitabDao
import com.qawmierp.apk.core.storage.PortalCacheDao
import com.qawmierp.apk.core.push.PushManager
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class FeesUiState(
    val isLoading: Boolean = false,
    val invoices: List<FeeInvoiceDto> = emptyList(),
    val totalPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val studentName: String? = null,
    val error: String? = null
)

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val items: List<NotificationDto> = emptyList(),
    val unreadCount: Int = 0,
    val error: String? = null
)

data class ChangePasswordUiState(
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
class UtilityViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    val sessionManager: SessionManager,
    private val portalCacheDao: PortalCacheDao,
    private val pendingAttendanceDao: PendingAttendanceDao,
    private val pendingHifzDao: PendingHifzDao,
    private val pendingKitabDao: PendingKitabDao,
    private val pushManager: PushManager,
    private val json: Json
) : ViewModel() {

    private val _feesState = MutableStateFlow(FeesUiState())
    val feesState: StateFlow<FeesUiState> = _feesState.asStateFlow()

    private val _notificationsState = MutableStateFlow(NotificationsUiState())
    val notificationsState: StateFlow<NotificationsUiState> = _notificationsState.asStateFlow()

    private val _changePasswordState = MutableStateFlow(ChangePasswordUiState())
    val changePasswordState: StateFlow<ChangePasswordUiState> = _changePasswordState.asStateFlow()

    fun loadFees() {
        viewModelScope.launch {
            _feesState.value = _feesState.value.copy(isLoading = true, error = null)
            val role = sessionManager.getUser()?.role
            if (!RoleRouter.isAdmin(role) && !RoleRouter.isTeacher(role)) {
                // Student/guardian/unknown: portal snapshot only, never
                // the generic student-fees endpoint (server 403).
                // Guardian fees come from the portal snapshot (selected child),
                // never the generic student-fees endpoint (portal read closed).
                when (val res = safeApiCall(json) {
                    apiService.getStudentPortal(sessionManager.getSelectedStudentId())
                }) {
                    is ApiResult.Success -> _feesState.value = FeesUiState(
                        isLoading = false,
                        invoices = res.data.fee_invoices,
                        totalPaid = res.data.total_paid,
                        totalDue = res.data.total_due,
                        studentName = res.data.active_student?.displayName
                    )
                    is ApiResult.Error -> _feesState.value =
                        _feesState.value.copy(isLoading = false, error = res.message)
                }
            } else if (RoleRouter.isTeacher(role)) {
                // Teachers have no fee screen; never the generic endpoint.
                _feesState.value = _feesState.value.copy(
                    isLoading = false, error = AppStrings.get(R.string.misc_portal_scope_only)
                )
            } else {
                when (val res = safeApiCall(json) { apiService.getStudentFees(limit = 100) }) {
                    is ApiResult.Success -> {
                        val invoices = res.data.map { f ->
                            FeeInvoiceDto(
                                id = f.id,
                                title = f.title,
                                payable_amount = f.amount,
                                paid_amount = f.paid_amount,
                                due_amount = (f.amount - f.paid_amount).coerceAtLeast(0.0),
                                due_date = f.due_date,
                                status = f.status
                            )
                        }
                        _feesState.value = FeesUiState(
                            isLoading = false,
                            invoices = invoices,
                            totalPaid = invoices.sumOf { it.paid_amount },
                            totalDue = invoices.sumOf { it.due_amount }
                        )
                    }
                    is ApiResult.Error -> _feesState.value =
                        _feesState.value.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _notificationsState.value = _notificationsState.value.copy(isLoading = true, error = null)
            when (val res = safeApiCall(json) { apiService.getNotifications() }) {
                is ApiResult.Success -> _notificationsState.value =
                    NotificationsUiState(
                        isLoading = false,
                        items = res.data,
                        unreadCount = res.meta?.unread_count
                            ?: res.data.count { !it.is_read }
                    )
                is ApiResult.Error -> _notificationsState.value =
                    _notificationsState.value.copy(isLoading = false, error = res.message)
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            when (val res = safeApiCall(json) {
                apiService.markNotifications(MarkNotificationRequest(mark_all = true))
            }) {
                is ApiResult.Success -> loadNotifications()
                is ApiResult.Error -> _notificationsState.value =
                    _notificationsState.value.copy(error = res.message)
            }
        }
    }

    fun changePassword(current: String, new: String, confirm: String) {
        val validationError = when {
            current.isBlank() -> AppStrings.get(R.string.misc_enter_current_password)
            new.length < 8 -> AppStrings.get(R.string.misc_new_password_min_length)
            new == current -> AppStrings.get(R.string.misc_new_password_same_as_current)
            new != confirm -> AppStrings.get(R.string.misc_new_password_mismatch)
            else -> null
        }
        if (validationError != null) {
            _changePasswordState.value = ChangePasswordUiState(error = validationError)
            return
        }
        viewModelScope.launch {
            _changePasswordState.value = ChangePasswordUiState(isLoading = true)
            when (val res = safeApiCall(json) {
                apiService.changePassword(ChangePasswordRequest(current, new))
            }) {
                is ApiResult.Success -> _changePasswordState.value = ChangePasswordUiState(
                    message = AppStrings.get(R.string.misc_password_changed)
                )
                is ApiResult.Error -> _changePasswordState.value =
                    ChangePasswordUiState(error = res.message)
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { apiService.logout() }
            // Offline portal cache and queued attendance belong to this user —
            // never leave them for the next login on a shared phone.
            runCatching { portalCacheDao.deleteAll() }
            runCatching { pendingAttendanceDao.deleteAll() }
            runCatching { pendingHifzDao.deleteAll() }
            runCatching { pendingKitabDao.deleteAll() }
            // No server token-removal route yet: clear + delete FCM token locally.
            runCatching { pushManager.onLogout() }
            sessionManager.clearSession()
            onDone()
        }
    }
}

@Composable
private fun ErrorRetry(message: String, onRetry: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onRetry, shape = MaterialTheme.shapes.small, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.misc_try_again)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeesScreen(
    onBack: () -> Unit,
    viewModel: UtilityViewModel = hiltViewModel()
) {
    val state by viewModel.feesState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadFees() }

    Scaffold(
        topBar = {
            QawmiTopBar(title = stringResource(R.string.fees), onBack = onBack)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading && state.invoices.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.primaryContainer) }
            }
            state.error?.let { err -> item { ErrorRetry(err) { viewModel.loadFees() } } }
            if (!state.isLoading && state.error == null) {
                item {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.studentName?.let { Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                            Text(stringResource(R.string.misc_total_paid, state.totalPaid.toInt()))
                            Text(
                                if (state.totalDue > 0) stringResource(R.string.misc_current_due, state.totalDue.toInt())
                                else stringResource(R.string.misc_no_due),
                                fontWeight = FontWeight.Bold,
                                color = if (state.totalDue > 0) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (state.invoices.isEmpty()) {
                    item { Text(stringResource(R.string.misc_no_fee_invoice)) }
                }
            }
            items(state.invoices) { fee ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(16.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                fee.title ?: fee.fee_type ?: fee.billing_period ?: stringResource(R.string.misc_monthly_fee),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                stringResource(R.string.misc_paid_due, fee.paid_amount.toInt(), fee.due_amount.toInt()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            fee.status?.let {
                                Text(AppStrings.get(R.string.misc_status_value, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(stringResource(R.string.misc_taka_amount, fee.payable_amount.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    viewModel: UtilityViewModel = hiltViewModel()
) {
    val state by viewModel.notificationsState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    Scaffold(
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.notifications),
                onBack = onBack,
                actions = {
                    TextButton(onClick = { viewModel.markAllRead() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.misc_mark_all_read)) }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading && state.items.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.primaryContainer) }
            }
            state.error?.let { err -> item { ErrorRetry(err) { viewModel.loadNotifications() } } }
            if (!state.isLoading && state.error == null && state.items.isEmpty()) {
                item { Text(stringResource(R.string.misc_no_notifications)) }
            }
            items(state.items) { n ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            n.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (n.is_read) FontWeight.Normal else FontWeight.Bold
                        )
                        if (n.displayText.isNotBlank()) {
                            Text(n.displayText, style = MaterialTheme.typography.bodyMedium)
                        }
                        n.displayTime?.let {
                            Text(
                                it.take(10),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: UtilityViewModel = hiltViewModel()
) {
    val session = viewModel.sessionManager
    val currentLang by session.languageFlow.collectAsStateWithLifecycle()
    val changePasswordState by viewModel.changePasswordState.collectAsStateWithLifecycle()
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showDeveloperOptions by remember { mutableStateOf(false) }
    var baseUrl by remember { mutableStateOf(session.getBaseUrl()) }
    var apiKey by remember { mutableStateOf(session.getApiKey()) }
    var savedBanner by remember { mutableStateOf(false) }

    LaunchedEffect(changePasswordState.message) {
        if (changePasswordState.message != null) {
            currentPassword = ""; newPassword = ""; confirmPassword = ""
        }
    }

    Scaffold(
        topBar = {
            QawmiTopBar(title = stringResource(R.string.settings), onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("${stringResource(R.string.language)}:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    modifier = Modifier.heightIn(min = 48.dp),
                    selected = currentLang == "bn",
                    onClick = { session.setLanguage("bn") },
                    label = { Text(stringResource(R.string.misc_bangla_default)) }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 48.dp),
                    selected = currentLang == "en",
                    onClick = { session.setLanguage("en") },
                    label = { Text("English") }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(stringResource(R.string.misc_change_password), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = { Text(stringResource(R.string.misc_current_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text(stringResource(R.string.misc_new_password_min_hint)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text(stringResource(R.string.misc_reenter_new_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )
            changePasswordState.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            changePasswordState.message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = { viewModel.changePassword(currentPassword, newPassword, confirmPassword) },
                enabled = !changePasswordState.isLoading,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (changePasswordState.isLoading) stringResource(R.string.misc_changing) else stringResource(R.string.misc_change_password_action))
            }

            // Server config / API key: admin & staff only. Guardians and
            // teachers never see developer options.
            if (RoleRouter.canSeeDeveloperOptions(session.getUser()?.role)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TextButton(onClick = { showDeveloperOptions = !showDeveloperOptions }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (showDeveloperOptions) stringResource(R.string.misc_hide_developer_options) else stringResource(R.string.misc_developer_options))
            }
            if (showDeveloperOptions) {
                Text(stringResource(R.string.server_settings), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text(stringResource(R.string.misc_base_url)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(stringResource(R.string.misc_api_key_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        session.setBaseUrl(baseUrl)
                        session.setApiKey(apiKey)
                        savedBanner = true
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.misc_save_server_configuration))
                }
                if (savedBanner) {
                    Text(stringResource(R.string.misc_saved), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                }
            }
            }

            OutlinedButton(
                onClick = { viewModel.logout(onLoggedOut) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.logout))
            }
        }
    }
}
