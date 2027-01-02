package com.qawmierp.apk.ui.academic

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.BulkAttendanceRecordDto
import com.qawmierp.apk.ui.components.ListSkeleton
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiHeaderIconButton
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSecondaryButton
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.QawmiTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class StatusOpt(val key: String, val labelRes: Int)

// Same keys/labels as the web AttendanceForm (server expects capitalised keys).
private val statusOptions = listOf(
    StatusOpt("Present", R.string.misc_present),
    StatusOpt("Absent", R.string.misc_absent),
    StatusOpt("Late", R.string.misc_late),
    StatusOpt("Leave", R.string.misc_leave)
)

/** Status accent (container to on-container) from theme tokens, dark-safe. */
@Composable
private fun statusColors(key: String): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (key) {
        "Absent" -> scheme.error to scheme.onError
        "Late" -> scheme.secondary to scheme.onSecondary
        "Leave" -> scheme.tertiary to scheme.onTertiary
        else -> scheme.primary to scheme.onPrimary
    }
}

private fun bn(n: Int): String =
    n.toString().map { if (it in '0'..'9') ('\u09E6' + (it - '0')) else it }.joinToString("")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    onBack: () -> Unit,
    onScanHajira: (() -> Unit)? = null,
    onAttendanceChanged: () -> Unit = {},
    viewModel: AcademicViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val statusMap = remember { mutableStateMapOf<String, String>() }
    val notesMap = remember { mutableStateMapOf<String, String>() }
    var dirtyStudentIds by remember { mutableStateOf(emptySet<String>()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(today) {
        viewModel.loadStudents(todayYmd = today)
        viewModel.refreshPendingCounts()
    }

    // Prefill today's already-marked attendance without overriding unsaved edits.
    LaunchedEffect(state.prefilledAttendance) {
        state.prefilledAttendance.forEach { (studentId, dto) ->
            if (studentId !in dirtyStudentIds) {
                AttendancePrefill.normalizeStatus(dto.status)?.let { statusMap[studentId] = it }
                dto.displayNote?.let { notesMap[studentId] = it }
            }
        }
    }

    // Filter/count remembered or derived, not recomputed per recomposition.
    val students = remember(state.students, query) {
        state.students.filter {
            query.isBlank() || it.displayName.contains(query, true) || (it.roll_number ?: "").contains(query, true)
        }
    }
    val all = state.students
    val statusCounts by remember(all) {
        derivedStateOf {
            statusOptions.associate { opt -> opt.key to all.count { statusMap[it.id] == opt.key } }
        }
    }
    fun count(k: String) = statusCounts[k] ?: 0
    val unmarked by remember(all) {
        derivedStateOf { all.count { statusMap[it.id] == null } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.misc_daily_attendance),
                subtitle = today,
                onBack = onBack,
                actions = {
                    if (state.pendingAttendanceCount > 0) {
                        QawmiBadge(
                            text = stringResource(
                                R.string.teacher_pending_short_badge,
                                bn(state.pendingAttendanceCount)
                            ),
                            tint = QawmiTint.Amber
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    onScanHajira?.let { openScan ->
                        QawmiHeaderIconButton(
                            icon = Icons.Default.QrCodeScanner,
                            contentDescription = stringResource(R.string.teacher_scan_hajira),
                            onClick = openScan
                        )
                    }
                }
            )
        },
        bottomBar = {
            // Batch 27 A2: same surface as the outer NavigationBar below it
            // (divider on top only) so save bar + nav read as one surface.
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Button(
                    onClick = {
                        val records = all.mapNotNull { s ->
                            statusMap[s.id]?.let {
                                BulkAttendanceRecordDto(s.id, it, notesMap[s.id]?.takeIf { n -> n.isNotBlank() })
                            }
                        }
                        viewModel.submitBulkAttendance(today, records) {
                            dirtyStudentIds = emptySet()
                            onAttendanceChanged()
                        }
                    },
                    enabled = all.size > unmarked && !state.isLoading,
                    shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Save, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isLoading) stringResource(R.string.misc_saving) else stringResource(R.string.misc_save_attendance), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.pendingAttendanceCount > 0) {
                item {
                    QawmiCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QawmiIconTile(Icons.Default.CloudUpload, QawmiTint.Amber)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(
                                        R.string.teacher_offline_attendance_pending,
                                        bn(state.pendingAttendanceCount)
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    stringResource(R.string.teacher_offline_attendance_pending_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            QawmiPrimaryButton(
                                text = if (state.isSyncingAttendance) {
                                    stringResource(R.string.teacher_syncing)
                                } else {
                                    stringResource(R.string.teacher_sync_now)
                                },
                                enabled = !state.isSyncingAttendance,
                                onClick = {
                                    viewModel.retryPendingAttendance(onSynced = onAttendanceChanged)
                                }
                            )
                        }
                    }
                }
            }
            state.attendanceSyncError?.let { syncErr ->
                item {
                    QawmiCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                syncErr,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.pendingAttendanceCount > 0) {
                                QawmiPrimaryButton(
                                    text = stringResource(R.string.portal_retry),
                                    enabled = !state.isSyncingAttendance,
                                    onClick = {
                                        viewModel.retryPendingAttendance(onSynced = onAttendanceChanged)
                                    }
                                )
                            }
                            QawmiSecondaryButton(
                                text = stringResource(R.string.portal_close),
                                onClick = { viewModel.dismissAttendanceSyncError() }
                            )
                        }
                    }
                }
            }
            state.statusMessage?.let { msg ->
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            state.error?.let { err ->
                item {
                    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.errorContainer).padding(16.dp)) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
            if (state.isLoading && state.students.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.primaryContainer) }
            }

            if (state.classes.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedClassId == null,
                                onClick = { viewModel.selectClass(null) },
                                label = { Text(stringResource(R.string.misc_all_jamaats)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(state.classes, key = { it.id }) { cls ->
                            FilterChip(
                                selected = state.selectedClassId == cls.id,
                                onClick = { viewModel.selectClass(cls.id) },
                                label = { Text(cls.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (state.prefilledCount > 0) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QawmiBadge(
                            text = stringResource(
                                R.string.teacher_attendance_prefilled_badge,
                                bn(state.prefilledCount)
                            ),
                            tint = QawmiTint.Emerald
                        )
                    }
                }
            }

            // Summary counters
            item {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        statusOptions.forEach { Counter(AppStrings.get(it.labelRes), count(it.key), statusColors(it.key).first) }
                        Counter(stringResource(R.string.misc_remaining), unmarked, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Bulk actions
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Present" to stringResource(R.string.misc_all_present), "Absent" to stringResource(R.string.misc_all_absent), "Leave" to stringResource(R.string.misc_all_leave)).forEach { (k, label) ->
                        OutlinedButton(
                            onClick = {
                                val updatedDirty = dirtyStudentIds.toMutableSet()
                                all.forEach {
                                    statusMap[it.id] = k
                                    updatedDirty.add(it.id)
                                }
                                dirtyStudentIds = updatedDirty
                            },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1) }
                    }
                }
            }

            // Search
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.misc_search_student_name_roll_number), style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(20.dp)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (students.isEmpty() && !state.isLoading) {
                item {
                    Text(stringResource(R.string.misc_no_student_found), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(24.dp))
                }
            }

            items(students, key = { it.id }) { s ->
                val current = statusMap[s.id]
                val wasPrefilled = s.id in state.prefilledAttendance
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(s.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    if (wasPrefilled) {
                                        QawmiBadge(
                                            text = stringResource(R.string.teacher_attendance_marked_tag),
                                            tint = QawmiTint.Teal
                                        )
                                    }
                                }
                                Text(s.displayClassName ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(stringResource(R.string.misc_roll_colon, s.roll_number ?: "-"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            statusOptions.forEach { st ->
                                val sel = current == st.key
                                val colors = statusColors(st.key)
                                Box(
                                    Modifier.weight(1f)
                                        .clip(MaterialTheme.shapes.small)
                                        .background(
                                            if (sel) colors.first
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable {
                                            statusMap[s.id] = st.key
                                            dirtyStudentIds = dirtyStudentIds + s.id
                                        }
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 4.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        AppStrings.get(st.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = if (sel) colors.second
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (current != null && current != "Present") {
                            OutlinedTextField(
                                value = notesMap[s.id] ?: "",
                                onValueChange = {
                                    notesMap[s.id] = it
                                    dirtyStudentIds = dirtyStudentIds + s.id
                                },
                                placeholder = { Text(stringResource(R.string.misc_enter_remarks_or_reason), style = MaterialTheme.typography.bodyMedium) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Counter(label: String, value: Int, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(bn(value), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
