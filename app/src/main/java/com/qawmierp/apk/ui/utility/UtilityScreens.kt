package com.qawmierp.apk.ui.utility

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
            val role = sessionManager.getUser()?.role?.lowercase()
            if (role in setOf("student", "parent", "guardian")) {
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
                        studentName = res.data.active_student?.full_name
                    )
                    is ApiResult.Error -> _feesState.value =
                        _feesState.value.copy(isLoading = false, error = res.message)
                }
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
            current.isBlank() -> "বর্তমান পাসওয়ার্ড দিন।"
            new.length < 8 -> "নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।"
            new == current -> "নতুন পাসওয়ার্ড বর্তমান পাসওয়ার্ডের মতো হতে পারবে না।"
            new != confirm -> "নতুন পাসওয়ার্ড দুইবার একই হয়নি।"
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
                    message = "পাসওয়ার্ড সফলভাবে পরিবর্তন হয়েছে।"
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
            sessionManager.clearSession()
            onDone()
        }
    }
}

@Composable
private fun ErrorRetry(message: String, onRetry: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onRetry) { Text("আবার চেষ্টা করুন") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeesScreen(
    onBack: () -> Unit,
    viewModel: UtilityViewModel = hiltViewModel()
) {
    val state by viewModel.feesState.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadFees() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.fees)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.isLoading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            state.error?.let { err -> item { ErrorRetry(err) { viewModel.loadFees() } } }
            if (!state.isLoading && state.error == null) {
                item {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            state.studentName?.let { Text(it, fontWeight = FontWeight.Bold) }
                            Text("মোট পরিশোধিত: ৳${state.totalPaid.toInt()}")
                            Text(
                                if (state.totalDue > 0) "বর্তমান বকেয়া: ৳${state.totalDue.toInt()}"
                                else "কোনো বকেয়া নেই",
                                fontWeight = FontWeight.Bold,
                                color = if (state.totalDue > 0) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (state.invoices.isEmpty()) {
                    item { Text("কোনো ফি ইনভয়েস তৈরি হয়নি।") }
                }
            }
            items(state.invoices) { fee ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                fee.title ?: fee.fee_type ?: fee.billing_period ?: "মাসিক ফি",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "পরিশোধিত: ৳${fee.paid_amount.toInt()} • বকেয়া: ৳${fee.due_amount.toInt()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            fee.status?.let {
                                Text("স্ট্যাটাস: $it", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text("৳${fee.payable_amount.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
    val state by viewModel.notificationsState.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notifications)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.markAllRead() }) { Text("সব পঠিত") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.isLoading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            state.error?.let { err -> item { ErrorRetry(err) { viewModel.loadNotifications() } } }
            if (!state.isLoading && state.error == null && state.items.isEmpty()) {
                item { Text("কোনো নোটিফিকেশন নেই।") }
            }
            items(state.items) { n ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(n.title, fontWeight = if (n.is_read) FontWeight.Normal else FontWeight.Bold)
                        if (n.displayText.isNotBlank()) {
                            Text(n.displayText, style = MaterialTheme.typography.bodySmall)
                        }
                        n.displayTime?.let {
                            Text(it.take(10), style = MaterialTheme.typography.labelSmall)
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
    val currentLang by session.languageFlow.collectAsState()
    val changePasswordState by viewModel.changePasswordState.collectAsState()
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
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("${stringResource(R.string.language)}:", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentLang == "bn",
                    onClick = { session.setLanguage("bn") },
                    label = { Text("বাংলা (ডিফল্ট)") }
                )
                FilterChip(
                    selected = currentLang == "en",
                    onClick = { session.setLanguage("en") },
                    label = { Text("English") }
                )
            }

            HorizontalDivider()
            Text("পাসওয়ার্ড পরিবর্তন", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = { Text("বর্তমান পাসওয়ার্ড") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text("নতুন পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("নতুন পাসওয়ার্ড আবার লিখুন") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            changePasswordState.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            changePasswordState.message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = { viewModel.changePassword(currentPassword, newPassword, confirmPassword) },
                enabled = !changePasswordState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (changePasswordState.isLoading) "পরিবর্তন হচ্ছে..." else "পাসওয়ার্ড পরিবর্তন করুন")
            }

            HorizontalDivider()
            // Server config is a developer option, hidden from normal users.
            TextButton(onClick = { showDeveloperOptions = !showDeveloperOptions }) {
                Text(if (showDeveloperOptions) "ডেভেলপার অপশন লুকান" else "ডেভেলপার অপশন")
            }
            if (showDeveloperOptions) {
                Text(stringResource(R.string.server_settings), fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("x-api-key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        session.setBaseUrl(baseUrl)
                        session.setApiKey(apiKey)
                        savedBanner = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("সার্ভার কনফিগারেশন সেভ করুন")
                }
                if (savedBanner) {
                    Text("সংরক্ষিত হয়েছে!", color = MaterialTheme.colorScheme.primary)
                }
            }

            OutlinedButton(
                onClick = { viewModel.logout(onLoggedOut) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.logout))
            }
        }
    }
}
