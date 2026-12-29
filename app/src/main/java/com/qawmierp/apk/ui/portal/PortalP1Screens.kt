package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.CreateLeaveRequest
import com.qawmierp.apk.core.network.dto.LeaveDto
import com.qawmierp.apk.core.network.dto.RoutineDto
import com.qawmierp.apk.core.network.safeApiCall
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

// ---------------------------------------------------------------- leave

data class TeacherLeaveUiState(
    val isLoading: Boolean = false,
    val items: List<LeaveDto> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class TeacherLeaveViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(TeacherLeaveUiState())
    val state: StateFlow<TeacherLeaveUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            when (val res = safeApiCall(json) { apiService.getTeacherLeaves() }) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    isLoading = false, items = res.data, error = null
                )
                is ApiResult.Error -> _state.value = _state.value.copy(
                    isLoading = false, error = res.message
                )
            }
        }
    }

    fun apply(type: String, fromDate: String, toDate: String, reason: String) {
        val validation = when {
            fromDate.isBlank() || toDate.isBlank() -> AppStrings.get(R.string.portal_leave_select_dates)
            toDate < fromDate -> AppStrings.get(R.string.portal_leave_end_before_start)
            reason.isBlank() -> AppStrings.get(R.string.portal_leave_reason_required)
            else -> null
        }
        if (validation != null) {
            _state.value = _state.value.copy(error = validation, message = null)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, message = null)
            when (val res = safeApiCall(json) {
                apiService.createTeacherLeave(
                    CreateLeaveRequest(
                        reason = reason.trim(),
                        from_date = fromDate,
                        to_date = toDate,
                        type = type
                    )
                )
            }) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(message = AppStrings.get(R.string.portal_leave_application_submitted))
                    load()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(
                    isLoading = false, error = res.message
                )
            }
        }
    }
}

private fun leaveStatusBn(status: String?): String = when (status?.uppercase()) {
    "PENDING" -> AppStrings.get(R.string.portal_leave_status_pending)
    "APPROVED" -> AppStrings.get(R.string.portal_leave_status_approved)
    "REJECTED" -> AppStrings.get(R.string.portal_leave_status_rejected)
    "CANCELLED", "CANCELED" -> AppStrings.get(R.string.portal_leave_status_cancelled)
    else -> status ?: "-"
}

private fun leaveTypeBn(type: String?): String = when (type?.uppercase()) {
    "CASUAL" -> AppStrings.get(R.string.portal_leave_type_casual)
    "SICK" -> AppStrings.get(R.string.portal_leave_type_sick)
    "EMERGENCY" -> AppStrings.get(R.string.portal_leave_type_emergency)
    "OTHER" -> AppStrings.get(R.string.portal_other)
    else -> type ?: AppStrings.get(R.string.portal_leave)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherLeaveScreen(
    onBack: () -> Unit,
    viewModel: TeacherLeaveViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var type by remember { mutableStateOf("CASUAL") }
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var pickingFrom by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(stringResource(R.string.portal_my_leave_applications), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary) }
            state.message?.let { msg ->
                item {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp)) {
                        Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            state.error?.let { err ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(12.dp)) {
                            Text(err, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        OutlinedButton(onClick = { viewModel.load() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.portal_retry)) }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.portal_new_application), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("CASUAL", "SICK", "EMERGENCY", "OTHER")) { t ->
                                FilterChip(
                                    selected = type == t,
                                    onClick = { type = t },
                                    label = { Text(leaveTypeBn(t), style = MaterialTheme.typography.labelLarge) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pickingFrom = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(if (fromDate.isBlank()) stringResource(R.string.portal_start_date) else fromDate, style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(onClick = { pickingFrom = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(if (toDate.isBlank()) stringResource(R.string.portal_end_date) else toDate, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        OutlinedTextField(
                            value = reason, onValueChange = { reason = it },
                            label = { Text(stringResource(R.string.portal_leave_reason)) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.apply(type, fromDate, toDate, reason) },
                            enabled = !state.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.portal_submit_application), fontWeight = FontWeight.Bold) }
                    }
                }
            }

            item {
                Text(stringResource(R.string.portal_my_applications), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            if (!state.isLoading && state.error == null && state.items.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)).padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(stringResource(R.string.portal_no_leave_applications), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            items(state.items, key = { it.id }) { leave ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                leaveTypeBn(leave.type),
                                Modifier.weight(1f),
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface
                            )
                            val status = leave.status.uppercase()
                            Text(
                                leaveStatusBn(leave.status),
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                color = when (status) {
                                    "APPROVED" -> MaterialTheme.colorScheme.primary
                                    "REJECTED" -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.secondary
                                },
                                modifier = Modifier.clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            stringResource(R.string.portal_date_range, leave.displayFrom ?: "-", leave.displayTo ?: "-") +
                                (leave.total_days?.let { stringResource(R.string.portal_days_suffix, it) } ?: ""),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        leave.reason?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }

    pickingFrom?.let { isFrom ->
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { pickingFrom = null },
            confirmButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        fmt.timeZone = TimeZone.getTimeZone("UTC")
                        val picked = fmt.format(Date(millis))
                        if (isFrom) fromDate = picked else toDate = picked
                    }
                    pickingFrom = null
                }) { Text(stringResource(R.string.portal_ok)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = { pickingFrom = null }) { Text(stringResource(R.string.portal_cancel)) }
            }
        ) { DatePicker(state = pickerState) }
    }
}

// ---------------------------------------------------------------- routine

@Composable
private fun RoutineRow(r: RoutineDto) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${r.start_time ?: ""} - ${r.end_time ?: ""}",
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary
            )
            Text(r.title, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            val sub = listOfNotNull(
                r.class_name,
                r.display_subtitle,
                (r.clean_room ?: r.room_number)?.let { stringResource(R.string.portal_room, it) }
            ).joinToString(" • ")
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Weekly routine list, Saturday-first, today highlighted. */
@Composable
fun WeeklyRoutineContent(routines: List<RoutineDto>) {
    val today = RoutineDays.todayIndex()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (routines.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)).padding(24.dp),
                contentAlignment = Alignment.Center
            ) { Text(stringResource(R.string.portal_no_routine_found), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        RoutineDays.groupByDay(routines).forEach { (label, dayRoutines) ->
            val isToday = RoutineDays.dayIndex(label) == today
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (isToday) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.portal_today),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            dayRoutines.forEach { RoutineRow(it) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineFrame(
    title: String,
    onBack: () -> Unit,
    isLoading: Boolean,
    error: String?,
    isOfflineCache: Boolean,
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isOfflineCache) item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(12.dp)) {
                    Text(stringResource(R.string.portal_offline_cache_notice), color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            if (isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary) }
            error?.let { err ->
                item {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(12.dp)) {
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item { content() }
        }
    }
}

@Composable
fun TeacherRoutineScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    val state by viewModel.teacherState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadTeacherPortal() }
    RoutineFrame(
        title = stringResource(R.string.portal_weekly_class_routine),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        isOfflineCache = state.isOfflineCache
    ) { WeeklyRoutineContent(state.data?.routines ?: emptyList()) }
}

@Composable
fun StudentRoutineScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    val state by viewModel.studentState.collectAsStateWithLifecycle()
    // Reloads with the guardian's selected child (SessionManager).
    LaunchedEffect(Unit) { viewModel.loadStudentPortal() }
    RoutineFrame(
        title = stringResource(R.string.portal_weekly_class_routine),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        isOfflineCache = state.isOfflineCache
    ) { WeeklyRoutineContent(state.data?.routines ?: emptyList()) }
}
