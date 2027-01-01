package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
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
import com.qawmierp.apk.core.attendanceStats
import com.qawmierp.apk.ui.components.ListSkeleton
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.QawmiTopBar
import com.qawmierp.apk.ui.components.hifzManzilText
import com.qawmierp.apk.ui.components.hifzSabakText
import com.qawmierp.apk.ui.components.hifzSabqiText
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.StudentPortalDto

private fun bn(s: String): String = s.map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

/** Common frame for student sub-pages: white top bar with back button, slate-50 body, offline/error banners. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentPageFrame(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    viewModel: PortalViewModel,
    content: LazyColumnScopeBuilder
) {
    val state by viewModel.studentState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadStudentPortal() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // Template header: 36dp back button, title 14 bold,
            // student name as 11sp emerald subtitle.
            QawmiTopBar(
                title = title,
                subtitle = state.data?.active_student?.displayName ?: subtitle,
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOfflineCache) item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(12.dp)) {
                    Text(stringResource(R.string.portal_offline_cache_notice), color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            if (state.isLoading && state.data == null) item { ListSkeleton() }
            else if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary) }
            state.error?.let { e -> item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(12.dp)) {
                    Text(e, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            } }
            state.data?.let { content(it) }
        }
    }
}

private typealias LazyColumnScopeBuilder = androidx.compose.foundation.lazy.LazyListScope.(StudentPortalDto) -> Unit

@Composable
private fun WhiteCard(
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // Template card: radius 16, card surface, hairline border, 14dp pad.
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 1.dp
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 1.dp
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
        }
    }
}

@Composable
private fun Pill(text: String, fg: Color) {
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(fg.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 4.dp))
}

private fun EmptyItem(scope: androidx.compose.foundation.lazy.LazyListScope, msgRes: Int) {
    scope.item {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(msgRes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------- Attendance ----------------
@Composable
fun StudentAttendanceScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    StudentPageFrame(stringResource(R.string.portal_daily_attendance_record), "", onBack, viewModel) { p ->
        fun c(k: String) = p.attendance.count { it.status.equals(k, true) }
        // Leave excluded from the denominator (web attendanceStats parity).
        val pct = attendanceStats(p.attendance.map { it.status }).percentage ?: 0
        item {
            WhiteCard {
                Text(stringResource(R.string.portal_attendance_rate), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${bn(pct.toString())}%", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                LinearProgressIndicator(progress = { pct / 100f }, Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(stringResource(R.string.portal_present) to "Present", stringResource(R.string.portal_absent) to "Absent", stringResource(R.string.portal_late) to "Late", stringResource(R.string.portal_leave) to "Leave").forEach { (l, k) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(bn(c(k).toString()), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = statusColor(k))
                            Text(l, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (p.attendance.isEmpty()) EmptyItem(this, R.string.portal_no_attendance_record)
        items(p.attendance) { a ->
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(bn(a.date), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        a.remarks?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    val key = a.status.replaceFirstChar { it.uppercase() }
                    Pill(statusLabel(key), statusColor(key))
                }
            }
        }
    }
}

@Composable
private fun statusColor(k: String): Color = when (k) {
    "Present" -> MaterialTheme.colorScheme.primary; "Absent" -> MaterialTheme.colorScheme.error; "Late" -> MaterialTheme.colorScheme.secondary; else -> MaterialTheme.colorScheme.tertiary
}
private fun statusLabel(k: String) = when (k) {
    "Present" -> AppStrings.get(R.string.portal_present); "Absent" -> AppStrings.get(R.string.portal_absent); "Late" -> AppStrings.get(R.string.portal_late); "Leave" -> AppStrings.get(R.string.portal_leave); else -> k
}

// ---------------- Hifz & Kitabat ----------------
@Composable
fun StudentAcademicScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    StudentPageFrame(stringResource(R.string.portal_hifz_kitabat_progress), "", onBack, viewModel) { p ->
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(stringResource(R.string.portal_hifz_tab, bn(p.hifz_logs.size.toString())), stringResource(R.string.portal_kitabat_tab, bn(p.kitab_logs.size.toString()))).forEachIndexed { i, l ->
                    val sel = tab == i
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .heightIn(min = 48.dp).clickable { tab = i }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(l, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        if (tab == 0) {
            if (p.hifz_logs.isEmpty()) EmptyItem(this, R.string.portal_no_hifz_record)
            items(p.hifz_logs) { h ->
                WhiteCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(bn(h.displayDate), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        h.status?.let { Pill(it, MaterialTheme.colorScheme.primary) }
                    }
                    Text(stringResource(R.string.portal_sabak_value, hifzSabakText(h)), fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.portal_sabqi_manzil_spaced, hifzSabqiText(h), hifzManzilText(h)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    h.remarks?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.portal_teacher_comment, it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
                }
            }
        } else {
            if (p.kitab_logs.isEmpty()) EmptyItem(this, R.string.portal_no_kitabat_record)
            items(p.kitab_logs) { k ->
                WhiteCard {
                    Text(bn(k.displayDate), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(k.kitab_name ?: stringResource(R.string.portal_kitab), fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.portal_page_range, bn((k.page_from ?: "-").toString()), bn((k.page_to ?: "-").toString())), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    k.remarks?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.portal_comment_value, it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
    }
}

// ---------------- Exams ----------------
@Composable
fun StudentExamsScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    var marksheet by remember { mutableStateOf<MarksheetData?>(null) }
    StudentPageFrame(stringResource(R.string.portal_exam_result_sheet), "", onBack, viewModel) { p ->
        if (p.exam_results.isEmpty()) EmptyItem(this, R.string.portal_no_exam_result_yet_period)
        val grouped = p.exam_results.groupBy {
            it.exam_id?.takeIf { id -> id.isNotBlank() }
                ?: it.exam_name ?: AppStrings.get(R.string.portal_exam)
        }
        grouped.forEach { (_, rawRows) ->
            // Subject order = server subject_serial (routine serial).
            val rows = ExamResultLogic.sortedBySubjectSerial(rawRows)
            val examTitle = rows.firstOrNull()?.exam_name
                ?: AppStrings.get(R.string.portal_exam)
            val summary = ExamResultLogic.summaryFor(
                p.exam_summaries, rows.firstOrNull()?.exam_id, examTitle
            )
            item {
                WhiteCard(onClick = {
                    marksheet = MarksheetData(
                        madrasa = p.madrasa,
                        student = p.active_student,
                        examTitle = summary?.displayTitle ?: examTitle,
                        sessionName = summary?.session_name
                            ?: p.active_student?.session_name
                            ?: summary?.exam_year,
                        rows = rows,
                        summary = summary,
                        classTeacherName = p.class_teacher?.name,
                        classTeacherDesignation = p.class_teacher?.designation
                    )
                }) {
                    val got = summary?.total_obtained
                        ?: rows.sumOf { it.marks_obtained ?: 0.0 }
                    val max = summary?.total_max
                        ?: rows.sumOf { it.total_marks ?: 0.0 }
                    val pct = summary?.percentage
                        ?: if (max > 0) got / max * 100.0 else null
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            QawmiBadge(
                                text = stringResource(R.string.portal_latest_exam_result),
                                tint = QawmiTint.Amber
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(examTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                stringResource(
                                    R.string.portal_total_marks,
                                    ExamResultLogic.marksText(got),
                                    ExamResultLogic.marksText(max)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            summary?.grade_label?.takeIf { it.isNotBlank() }?.let {
                                Spacer(Modifier.height(4.dp))
                                Pill(it, MaterialTheme.colorScheme.tertiary)
                            }
                        }
                        if (pct != null) {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(QawmiTint.Emerald.container)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    ExamResultLogic.marksText(
                                        kotlin.math.round(pct * 10) / 10.0
                                    ) + "%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = QawmiTint.Emerald.content
                                )
                            }
                        }
                    }
                    // Merit position, big — only when the server sent it.
                    ExamResultLogic.positionText(summary)?.let { position ->
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFFFFBEB))
                                .border(
                                    1.dp, Color(0xFFF59E0B),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    R.string.portal_merit_position_value, position
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    rows.forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(r.subject_name ?: "-", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                ExamResultLogic.marksText(r.marks_obtained) + "/" +
                                    ExamResultLogic.marksText(r.total_marks),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            // Every subject shows a grade: server grade,
                            // web-scale fallback only when it is missing.
                            ExamResultLogic.gradeLabel(r)?.let {
                                Spacer(Modifier.width(8.dp))
                                Pill(it, MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.portal_view_marksheet),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
    marksheet?.let { data ->
        MarksheetDialog(data = data, onDismiss = { marksheet = null })
    }
}

// ---------------- Assignments ----------------
@Composable
fun StudentAssignmentsScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    // StudentPageFrame reloads the portal with the selected child id.
    StudentPageFrame(stringResource(R.string.portal_assignments_homework), "", onBack, viewModel) { p ->
        if (p.assignments.isEmpty()) EmptyItem(this, R.string.portal_no_assignments)
        items(p.assignments, key = { it.id }) { a ->
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        a.title.ifBlank { stringResource(R.string.portal_assignments) },
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface
                    )
                    (a.type_bangla ?: a.type)?.let {
                        Pill(it, MaterialTheme.colorScheme.primary)
                    }
                }
                val meta = listOfNotNull(
                    a.subject_name,
                    a.teacher_name?.let { stringResource(R.string.portal_teacher_name, it) },
                    a.assigned_date?.let { stringResource(R.string.portal_assigned_date, bn(it)) },
                    a.due_date?.let { stringResource(R.string.portal_due_date, bn(it)) }
                ).joinToString(" • ")
                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                a.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                val pages = listOfNotNull(a.page_from, a.page_to).joinToString(" - ")
                if (pages.isNotBlank()) {
                    Text(stringResource(R.string.portal_page_value, bn(pages)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---------------- Holidays ----------------
private fun holidayCategoryBn(category: String?): String = when (category) {
    "exam_vacation" -> AppStrings.get(R.string.portal_holiday_exam_vacation)
    "eid_vacation" -> AppStrings.get(R.string.portal_holiday_eid)
    "ramadan" -> AppStrings.get(R.string.portal_holiday_ramadan)
    "religious" -> AppStrings.get(R.string.portal_holiday_religious)
    "national" -> AppStrings.get(R.string.portal_holiday_national)
    "emergency" -> AppStrings.get(R.string.portal_holiday_emergency)
    "general" -> AppStrings.get(R.string.portal_holiday_general)
    else -> category ?: AppStrings.get(R.string.portal_leave)
}

@Composable
fun StudentHolidaysScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    StudentPageFrame(stringResource(R.string.portal_holiday_list), "", onBack, viewModel) { p ->
        if (p.holidays.isEmpty()) EmptyItem(this, R.string.portal_no_holiday_announcement)
        items(p.holidays, key = { it.id }) { h ->
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        h.title.ifBlank { stringResource(R.string.portal_leave) },
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface
                    )
                    Pill(holidayCategoryBn(h.category), MaterialTheme.colorScheme.tertiary)
                }
                Text(
                    stringResource(R.string.portal_date_range, bn(h.start_date ?: "-"), bn(h.end_date ?: "-")) +
                        (h.total_days?.let { stringResource(R.string.portal_days_suffix, bn(it.toString())) } ?: ""),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                h.reopen_date?.let {
                    Text(
                        stringResource(R.string.portal_madrasa_reopen, bn(it)) + (h.reopen_time?.let { t -> " • $t" } ?: ""),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary
                    )
                }
                h.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
