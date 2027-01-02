package com.qawmierp.apk.ui.utility

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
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
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiHeroCard
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.QawmiTopBar
import com.qawmierp.apk.ui.theme.QawmiPalette
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.ChangePasswordRequest
import com.qawmierp.apk.core.network.dto.FeeInvoiceDto
import com.qawmierp.apk.core.network.dto.MarkNotificationRequest
import com.qawmierp.apk.core.network.dto.NotificationDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.FaceEmbeddingDao
import com.qawmierp.apk.core.storage.PendingAttendanceDao
import com.qawmierp.apk.core.storage.PendingHifzDao
import com.qawmierp.apk.core.storage.PendingKitabDao
import com.qawmierp.apk.core.storage.PortalCacheDao
import com.qawmierp.apk.core.push.PushManager
import com.qawmierp.apk.core.push.PushRegistrationFailure
import com.qawmierp.apk.core.push.PushRegistrationState
import com.qawmierp.apk.core.push.PushRegistrationStatus
import com.qawmierp.apk.core.push.PushTestOutcome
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

/** Settings push section: server token count + last test-send result. */
data class PushSettingsUiState(
    val isLoadingStatus: Boolean = false,
    val tokenCount: Int? = null,
    val withStudent: Int? = null,
    val fcmConfigured: Boolean? = null,
    val statusLoadFailed: Boolean = false,
    val isSendingTest: Boolean = false,
    val testOutcome: PushTestOutcome? = null,
    val testSent: Int = 0,
    val testFailed: Int = 0,
    val testErrorDetail: String? = null,
    val testRequestFailed: Boolean = false
)

@HiltViewModel
class UtilityViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    val sessionManager: SessionManager,
    private val portalCacheDao: PortalCacheDao,
    private val pendingAttendanceDao: PendingAttendanceDao,
    private val pendingHifzDao: PendingHifzDao,
    private val pendingKitabDao: PendingKitabDao,
    private val faceEmbeddingDao: FaceEmbeddingDao,
    private val pushManager: PushManager,
    private val json: Json
) : ViewModel() {

    private val _feesState = MutableStateFlow(FeesUiState())
    val feesState: StateFlow<FeesUiState> = _feesState.asStateFlow()

    private val _notificationsState = MutableStateFlow(NotificationsUiState())
    val notificationsState: StateFlow<NotificationsUiState> = _notificationsState.asStateFlow()

    private val _changePasswordState = MutableStateFlow(ChangePasswordUiState())
    val changePasswordState: StateFlow<ChangePasswordUiState> = _changePasswordState.asStateFlow()

    /** Live outcome of the last device-token registration attempt. */
    val pushRegistrationStatus: StateFlow<PushRegistrationStatus> =
        pushManager.registrationStatus

    private val _pushSettingsState = MutableStateFlow(PushSettingsUiState())
    val pushSettingsState: StateFlow<PushSettingsUiState> =
        _pushSettingsState.asStateFlow()

    fun loadPushStatus() {
        viewModelScope.launch {
            _pushSettingsState.value = _pushSettingsState.value.copy(
                isLoadingStatus = true, statusLoadFailed = false
            )
            when (val res = safeApiCall(json) { apiService.getPushTokenStatus() }) {
                is ApiResult.Success -> _pushSettingsState.value =
                    _pushSettingsState.value.copy(
                        isLoadingStatus = false,
                        tokenCount = res.data.tokenCount,
                        withStudent = res.data.withStudent,
                        fcmConfigured = res.data.fcmConfigured,
                        statusLoadFailed = false
                    )
                is ApiResult.Error -> _pushSettingsState.value =
                    _pushSettingsState.value.copy(
                        isLoadingStatus = false, statusLoadFailed = true
                    )
            }
        }
    }

    /** Manual re-register from Settings, then refresh the server count. */
    fun retryPushRegistration() {
        pushManager.registerCurrentToken(force = true)
        // Registration is async (FCM fetch + POST); refresh the count a
        // moment later so the number reflects the retry.
        viewModelScope.launch {
            kotlinx.coroutines.delay(4_000)
            loadPushStatus()
        }
    }

    fun sendPushTest() {
        if (_pushSettingsState.value.isSendingTest) return
        viewModelScope.launch {
            _pushSettingsState.value = _pushSettingsState.value.copy(
                isSendingTest = true, testOutcome = null, testRequestFailed = false
            )
            when (val res = safeApiCall(json) { apiService.sendPushTest() }) {
                is ApiResult.Success -> {
                    val data = res.data
                    _pushSettingsState.value = _pushSettingsState.value.copy(
                        isSendingTest = false,
                        tokenCount = data.tokenCount,
                        fcmConfigured = data.fcmConfigured,
                        testOutcome = PushManager.pushTestOutcome(data),
                        testSent = data.sent,
                        testFailed = data.failed,
                        testErrorDetail = data.oauthErrorCode
                            ?.takeIf { it.isNotBlank() } ?: data.firstErrorText()
                    )
                }
                is ApiResult.Error -> _pushSettingsState.value =
                    _pushSettingsState.value.copy(
                        isSendingTest = false, testRequestFailed = true
                    )
            }
        }
    }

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

    fun markAllRead(onUnreadChanged: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = safeApiCall(json) {
                apiService.markNotifications(MarkNotificationRequest(mark_all = true))
            }) {
                is ApiResult.Success -> {
                    loadNotifications()
                    onUnreadChanged()
                }
                is ApiResult.Error -> _notificationsState.value =
                    _notificationsState.value.copy(error = res.message)
            }
        }
    }

    fun markOneRead(notificationId: String, onUnreadChanged: () -> Unit = {}) {
        if (notificationId.isBlank()) return
        viewModelScope.launch {
            when (val res = safeApiCall(json) {
                apiService.markNotifications(MarkNotificationRequest(notification_id = notificationId))
            }) {
                is ApiResult.Success -> {
                    val updatedItems = _notificationsState.value.items.map { item ->
                        if (item.id == notificationId) item.copy(is_read = true) else item
                    }
                    val nextUnread = res.data.unread_count
                        ?: updatedItems.count { !it.is_read }
                    _notificationsState.value = _notificationsState.value.copy(
                        items = updatedItems,
                        unreadCount = nextUnread
                    )
                    onUnreadChanged()
                }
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
            runCatching { apiService.logout().body()?.close() }
            // Offline portal cache and queued attendance belong to this user —
            // never leave them for the next login on a shared phone.
            runCatching { portalCacheDao.deleteAll() }
            runCatching { pendingAttendanceDao.deleteAll() }
            runCatching { pendingHifzDao.deleteAll() }
            runCatching { pendingKitabDao.deleteAll() }
            // Face templates are biometric data of this teacher's classes.
            runCatching { faceEmbeddingDao.deleteAll() }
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
                    // Template fees hero: gradient due card with status pill.
                    QawmiHeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.portal_current_due_label),
                                    fontSize = 12.sp,
                                    color = QawmiPalette.Brand100
                                )
                                Text(
                                    text = if (state.totalDue > 0) {
                                        stringResource(R.string.portal_due_badge)
                                    } else {
                                        stringResource(R.string.portal_fully_paid) + " ✓"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.15f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                stringResource(
                                    R.string.portal_taka_amount,
                                    state.totalDue.toInt().toString()
                                ),
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            state.studentName?.let {
                                Text(
                                    it,
                                    fontSize = 11.5.sp,
                                    color = QawmiPalette.Brand100
                                )
                            }
                            Text(
                                stringResource(R.string.misc_total_paid, state.totalPaid.toInt()),
                                fontSize = 11.5.sp,
                                color = QawmiPalette.Brand100.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
                if (state.invoices.isNotEmpty()) {
                    item {
                        QawmiSectionHeader(
                            title = stringResource(R.string.portal_payment_history),
                            icon = Icons.Default.AccountBalanceWallet,
                            iconTint = QawmiTint.Sky
                        )
                    }
                }
                if (state.invoices.isEmpty()) {
                    item { Text(stringResource(R.string.misc_no_fee_invoice)) }
                }
            }
            items(state.invoices) { fee ->
                QawmiCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                fee.title ?: fee.fee_type ?: fee.billing_period
                                    ?: stringResource(R.string.misc_monthly_fee),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(
                                    R.string.misc_paid_due,
                                    fee.paid_amount.toInt(), fee.due_amount.toInt()
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            fee.status?.let {
                                Text(
                                    AppStrings.get(R.string.misc_status_value, it),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                stringResource(
                                    R.string.misc_taka_amount, fee.payable_amount.toInt()
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            QawmiBadge(
                                text = stringResource(
                                    if (fee.due_amount > 0) R.string.portal_due_badge
                                    else R.string.portal_paid_badge
                                ),
                                tint = if (fee.due_amount > 0) QawmiTint.Rose
                                else QawmiTint.Emerald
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
fun NotificationsScreen(
    onBack: () -> Unit,
    onUnreadChanged: () -> Unit = {},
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
                    TextButton(
                        onClick = { viewModel.markAllRead(onUnreadChanged) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.misc_mark_all_read)) }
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
            items(state.items, key = { it.id.ifBlank { "${it.title}_${it.displayTime}" } }) { n ->
                QawmiCard(
                    onClick = if (!n.is_read && n.id.isNotBlank()) {
                        { viewModel.markOneRead(n.id, onUnreadChanged) }
                    } else null
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        QawmiIconTile(
                            Icons.Default.Notifications,
                            if (n.is_read) QawmiTint.Sky else QawmiTint.Amber
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    n.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (n.is_read) FontWeight.Medium
                                    else FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!n.is_read) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(QawmiPalette.Amber500)
                                    )
                                }
                            }
                            if (n.displayText.isNotBlank()) {
                                Text(
                                    n.displayText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Template settings: grouped cards with tinted icon tiles.
            QawmiCard {
            QawmiSectionHeader(
                title = stringResource(R.string.language),
                icon = Icons.Default.Language,
                iconTint = QawmiTint.Emerald
            )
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
            }

            // Push notification status/test — every role (guardian, teacher,
            // admin): permission, device registration, server token count,
            // and a test send, so "push আসে না" is diagnosable on the phone.
            PushSettingsCard(viewModel)

            QawmiCard {
            QawmiSectionHeader(
                title = stringResource(R.string.misc_change_password),
                icon = Icons.Default.Lock,
                iconTint = QawmiTint.Amber
            )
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = QawmiPalette.Brand600,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (changePasswordState.isLoading) stringResource(R.string.misc_changing) else stringResource(R.string.misc_change_password_action))
            }
            }

            // Server config / API key: admin & staff only. Guardians and
            // teachers never see developer options.
            if (RoleRouter.canSeeDeveloperOptions(session.getUser()?.role)) {
            QawmiCard {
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

@Composable
private fun PushSettingsCard(viewModel: UtilityViewModel) {
    val context = LocalContext.current
    val registration by viewModel.pushRegistrationStatus.collectAsStateWithLifecycle()
    val pushState by viewModel.pushSettingsState.collectAsStateWithLifecycle()

    fun permissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(permissionGranted()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = permissionGranted() }

    LaunchedEffect(Unit) {
        granted = permissionGranted()
        viewModel.loadPushStatus()
    }
    // A registration finishing while Settings is open changes the server
    // count — refresh it so the number never contradicts the status line.
    LaunchedEffect(registration.state) {
        if (registration.state == PushRegistrationState.SUCCESS) {
            viewModel.loadPushStatus()
        }
    }

    QawmiCard {
        QawmiSectionHeader(
            title = stringResource(R.string.push_settings_title),
            icon = Icons.Default.Notifications,
            iconTint = QawmiTint.Sky
        )

        Text(
            text = stringResource(
                if (granted) R.string.push_permission_allowed
                else R.string.push_permission_denied
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = if (granted) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.error
        )
        if (!granted) {
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.push_permission_allow_button))
            }
        }

        val registrationText = when (registration.state) {
            PushRegistrationState.IDLE ->
                stringResource(R.string.push_registration_idle)
            PushRegistrationState.IN_PROGRESS ->
                stringResource(R.string.push_registration_in_progress)
            PushRegistrationState.SUCCESS ->
                stringResource(R.string.push_registration_success)
            PushRegistrationState.FAILED -> when (registration.failure) {
                PushRegistrationFailure.FCM_TOKEN_UNAVAILABLE ->
                    stringResource(R.string.push_registration_failed_fcm)
                PushRegistrationFailure.NETWORK ->
                    stringResource(R.string.push_registration_failed_network)
                PushRegistrationFailure.SERVER_ERROR, null -> {
                    val base = registration.httpCode?.let {
                        stringResource(R.string.push_registration_failed_server, it)
                    } ?: stringResource(R.string.push_registration_failed_server_no_code)
                    registration.detail?.let { "$base\n$it" } ?: base
                }
            }
        }
        Text(
            text = registrationText,
            style = MaterialTheme.typography.bodyMedium,
            color = if (registration.state == PushRegistrationState.FAILED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        if (registration.state != PushRegistrationState.IN_PROGRESS) {
            OutlinedButton(
                onClick = { viewModel.retryPushRegistration() },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.push_registration_retry_button))
            }
        }

        when {
            pushState.isLoadingStatus && pushState.tokenCount == null -> Text(
                stringResource(R.string.push_server_token_count_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            pushState.tokenCount != null -> Text(
                stringResource(
                    R.string.push_server_token_count, pushState.tokenCount ?: 0
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            pushState.statusLoadFailed -> Text(
                stringResource(R.string.push_server_status_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (pushState.fcmConfigured == false) {
            Text(
                stringResource(R.string.push_server_fcm_not_configured),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = { viewModel.sendPushTest() },
            enabled = !pushState.isSendingTest,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = QawmiPalette.Brand600,
                contentColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(
                stringResource(
                    if (pushState.isSendingTest) R.string.push_test_sending
                    else R.string.push_test_button
                )
            )
        }

        val testText: String? = when {
            pushState.testRequestFailed ->
                stringResource(R.string.push_test_request_failed)
            else -> when (pushState.testOutcome) {
                null -> null
                PushTestOutcome.SENT ->
                    stringResource(R.string.push_test_sent, pushState.testSent)
                PushTestOutcome.NO_TOKEN ->
                    stringResource(R.string.push_test_no_token)
                PushTestOutcome.FCM_NOT_CONFIGURED ->
                    stringResource(R.string.push_test_fcm_not_configured)
                PushTestOutcome.FCM_AUTH_ERROR -> stringResource(
                    R.string.push_test_fcm_auth_error,
                    pushState.testErrorDetail?.let {
                        stringResource(R.string.push_test_fcm_auth_error_code, it)
                    } ?: ""
                )
                PushTestOutcome.SEND_FAILED -> stringResource(
                    R.string.push_test_send_failed,
                    pushState.testFailed,
                    pushState.testErrorDetail?.let {
                        stringResource(R.string.push_test_error_detail, it)
                    } ?: ""
                )
            }
        }
        testText?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (pushState.testOutcome == PushTestOutcome.SENT) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }
    }
}
