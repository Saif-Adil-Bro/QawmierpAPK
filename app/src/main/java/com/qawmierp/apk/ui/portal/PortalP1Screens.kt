package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800)
                    }
                    Text(stringResource(R.string.portal_my_leave_applications), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }
            state.message?.let { msg ->
                item {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFECFDF5)).padding(12.dp)) {
                        Text(msg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF065F46))
                    }
                }
            }
            state.error?.let { err ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1F2)).padding(12.dp)) {
                            Text(err, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF9F1239))
                        }
                        OutlinedButton(onClick = { viewModel.load() }) { Text(stringResource(R.string.portal_retry)) }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.portal_new_application), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("CASUAL", "SICK", "EMERGENCY", "OTHER").forEach { t ->
                                FilterChip(
                                    selected = type == t,
                                    onClick = { type = t },
                                    label = { Text(leaveTypeBn(t), fontSize = 11.sp) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pickingFrom = true }, modifier = Modifier.weight(1f)) {
                                Text(if (fromDate.isBlank()) stringResource(R.string.portal_start_date) else fromDate, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { pickingFrom = false }, modifier = Modifier.weight(1f)) {
                                Text(if (toDate.isBlank()) stringResource(R.string.portal_end_date) else toDate, fontSize = 12.sp)
                            }
                        }
                        OutlinedTextField(
                            value = reason, onValueChange = { reason = it },
                            label = { Text(stringResource(R.string.portal_leave_reason), fontSize = 12.sp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.apply(type, fromDate, toDate, reason) },
                            enabled = !state.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = WebColors.Emerald600),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.portal_submit_application), fontWeight = FontWeight.Bold) }
                    }
                }
            }

            item {
                Text(stringResource(R.string.portal_my_applications), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
            }
            if (!state.isLoading && state.error == null && state.items.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(stringResource(R.string.portal_no_leave_applications), fontSize = 12.sp, color = WebColors.Slate400) }
                }
            }
            items(state.items, key = { it.id }) { leave ->
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                leaveTypeBn(leave.type),
                                Modifier.weight(1f),
                                fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                            )
                            val status = leave.status.uppercase()
                            Text(
                                leaveStatusBn(leave.status),
                                fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                color = when (status) {
                                    "APPROVED" -> Color(0xFF047857)
                                    "REJECTED" -> Color(0xFFBE123C)
                                    else -> Color(0xFFB45309)
                                },
                                modifier = Modifier.clip(RoundedCornerShape(50))
                                    .background(WebColors.Slate100)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            stringResource(R.string.portal_date_range, leave.displayFrom ?: "-", leave.displayTo ?: "-") +
                                (leave.total_days?.let { stringResource(R.string.portal_days_suffix, it) } ?: ""),
                            fontSize = 11.sp, color = WebColors.Slate500
                        )
                        leave.reason?.takeIf { it.isNotBlank() }?.let {
                            Text(it, fontSize = 12.sp, color = WebColors.Slate800)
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
                TextButton(onClick = {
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
                TextButton(onClick = { pickingFrom = null }) { Text(stringResource(R.string.portal_cancel)) }
            }
        ) { DatePicker(state = pickerState) }
    }
}

// ---------------------------------------------------------------- routine

@Composable
private fun RoutineRow(r: RoutineDto) {
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${r.start_time ?: ""} - ${r.end_time ?: ""}",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4338CA)
            )
            Text(r.title, fontWeight = FontWeight.Black, fontSize = 14.sp, color = WebColors.Slate900)
            val sub = listOfNotNull(
                r.class_name,
                r.display_subtitle,
                (r.clean_room ?: r.room_number)?.let { stringResource(R.string.portal_room, it) }
            ).joinToString(" • ")
            if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
        }
    }
}

/** Weekly routine list, Saturday-first, today highlighted. */
@Composable
fun WeeklyRoutineContent(routines: List<RoutineDto>) {
    val today = RoutineDays.todayIndex()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (routines.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(24.dp),
                contentAlignment = Alignment.Center
            ) { Text(stringResource(R.string.portal_no_routine_found), fontSize = 12.sp, color = WebColors.Slate400) }
        }
        RoutineDays.groupByDay(routines).forEach { (label, dayRoutines) ->
            val isToday = RoutineDays.dayIndex(label) == today
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    color = if (isToday) WebColors.Emerald700 else WebColors.Slate900
                )
                if (isToday) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.portal_today),
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(WebColors.Emerald600)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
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
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800)
                    }
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isOfflineCache) item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFBEB)).padding(10.dp)) {
                    Text(stringResource(R.string.portal_offline_cache_notice), color = Color(0xFF78350F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }
            error?.let { err ->
                item {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1F2)).padding(10.dp)) {
                        Text(err, color = Color(0xFF9F1239), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
