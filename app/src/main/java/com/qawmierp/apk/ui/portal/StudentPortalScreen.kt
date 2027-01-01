package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.ui.components.PortalSkeleton
import com.qawmierp.apk.ui.navigation.Routes
import kotlinx.coroutines.launch

private data class SNav(val labelRes: Int, val icon: ImageVector, val route: String?)

// Mirrors web PortalNav.tsx
private val studentDrawer = listOf(
    SNav(R.string.portal_dashboard_overview, Icons.Default.Dashboard, Routes.STUDENT_PORTAL),
    SNav(R.string.portal_daily_attendance_record, Icons.Default.CalendarMonth, Routes.STUDENT_ATTENDANCE),
    SNav(R.string.portal_hifz_kitabat_progress, Icons.Default.School, Routes.STUDENT_ACADEMIC),
    SNav(R.string.portal_exam_result_sheet, Icons.Default.EmojiEvents, Routes.STUDENT_EXAMS),
    SNav(R.string.portal_fee_payment_history, Icons.Default.CreditCard, Routes.FEES),
    SNav(R.string.portal_weekly_class_routine, Icons.Default.Schedule, Routes.STUDENT_ROUTINE),
    SNav(R.string.portal_assignments_homework, Icons.Default.Assignment, Routes.STUDENT_ASSIGNMENTS),
    SNav(R.string.portal_holiday_list, Icons.Default.EventBusy, Routes.STUDENT_HOLIDAYS),
    SNav(R.string.portal_messages, Icons.Default.Chat, Routes.MESSAGES),
    SNav(R.string.portal_application_feedback, Icons.Default.Feedback, Routes.GUARDIAN_FEEDBACK),
    SNav(R.string.portal_id_card_certificate, Icons.Default.Badge, Routes.GUARDIAN_DOCUMENTS),
    SNav(R.string.portal_madrasa_notice_board, Icons.Default.Notifications, Routes.NOTIFICATIONS),
)

private data class QuickItem(val titleRes: Int, val subRes: Int, val icon: ImageVector, val route: String?)

private val quickItems = listOf(
    QuickItem(R.string.portal_daily_attendance, R.string.portal_monthly_attendance, Icons.Default.CalendarMonth, Routes.STUDENT_ATTENDANCE),
    QuickItem(R.string.portal_hifz_and_lessons, R.string.portal_sabak_amukhta, Icons.Default.School, Routes.STUDENT_ACADEMIC),
    QuickItem(R.string.portal_exam_results, R.string.portal_marksheet_merit, Icons.Default.EmojiEvents, Routes.STUDENT_EXAMS),
    QuickItem(R.string.portal_fee_and_receipts, R.string.portal_payment_history, Icons.Default.CreditCard, Routes.FEES),
    QuickItem(R.string.portal_class_routine, R.string.portal_weekly_schedule, Icons.Default.Schedule, Routes.STUDENT_ROUTINE),
    QuickItem(R.string.portal_assignments, R.string.portal_homework, Icons.Default.Assignment, Routes.STUDENT_ASSIGNMENTS),
    QuickItem(R.string.portal_holiday_list, R.string.portal_holiday_opening_dates, Icons.Default.EventBusy, Routes.STUDENT_HOLIDAYS),
    QuickItem(R.string.portal_messages, R.string.portal_message_teachers_office, Icons.Default.Chat, Routes.MESSAGES),
    QuickItem(R.string.portal_application_feedback, R.string.portal_guardian_application, Icons.Default.Feedback, Routes.GUARDIAN_FEEDBACK),
    QuickItem(R.string.portal_id_card_certificate, R.string.portal_view_card_certificate, Icons.Default.Badge, Routes.GUARDIAN_DOCUMENTS),
)

private val quickItemRows = quickItems.chunked(2)

private fun bn(s: String): String = s.map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalScreen(
    onNavigate: (String) -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.studentState.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val messagingUnread by viewModel.messagingUnread.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val portal = state.data
    val student = portal?.active_student

    LaunchedEffect(Unit) { viewModel.loadStudentPortal() }

    // Attendance counts remembered, not recomputed on every recomposition.
    val attendanceCounts = remember(portal?.attendance) {
        val list = portal?.attendance ?: emptyList()
        Triple(
            list.count { it.status.equals("present", true) },
            list.count { it.status.equals("absent", true) },
            list.size
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.inverseSurface, drawerShape = RoundedCornerShape(0.dp)) {
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.inverseSurface).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.School, null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.portal_qawmi_erp), color = MaterialTheme.colorScheme.inverseOnSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.portal_guardian_student_portal), color = MaterialTheme.colorScheme.primaryContainer, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                    }
                }
                Column(Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    studentDrawer.forEachIndexed { i, item ->
                        val active = i == 0
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable(enabled = item.route != null) {
                                    scope.launch { drawerState.close() }
                                    item.route?.takeIf { it != Routes.STUDENT_PORTAL }?.let(onNavigate)
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(item.icon, null, Modifier.size(20.dp), tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f))
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(item.labelRes), Modifier.weight(1f), color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            if (item.route == Routes.MESSAGES && messagingUnread > 0) {
                                Text(
                                    if (messagingUnread > 99) "99+" else messagingUnread.toString(),
                                    color = MaterialTheme.colorScheme.onError, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.error)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (item.route == Routes.NOTIFICATIONS && unreadCount > 0) {
                                Text(
                                    if (unreadCount > 99) "99+" else unreadCount.toString(),
                                    color = MaterialTheme.colorScheme.onError, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.error)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (active) Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary))
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, null, tint = MaterialTheme.colorScheme.onSurface) }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.portal_guardian_student_portal), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(student?.full_name ?: "", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                        }
                        IconButton(onClick = { onNavigate(Routes.NOTIFICATIONS) }) {
                            BadgedBox(badge = {
                                if (unreadCount > 0) {
                                    Badge { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) }
                                }
                            }) {
                                Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { viewModel.loadStudentPortal(forceRefresh = true) }) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.portal_refresh), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onNavigate(Routes.SETTINGS) }) { Icon(Icons.Default.Settings, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isOfflineCache) {
                    item {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(12.dp)) {
                            Text(stringResource(R.string.portal_offline_cache_notice), color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (state.isLoading && portal == null) {
                    item { PortalSkeleton() }
                } else if (state.isLoading) {
                    item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary) }
                }
                state.error?.let { err ->
                    item {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Button(onClick = { viewModel.loadStudentPortal(forceRefresh = true) }) {
                                Text(stringResource(R.string.portal_retry))
                            }
                        }
                    }
                }

                if (portal != null) {
                    if (portal.students.size > 1) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.portal_select_child, bn(portal.students.size.toString())), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(portal.students) { child ->
                                        val sel = child.id == student?.id
                                        Box(
                                            Modifier.clip(RoundedCornerShape(12.dp))
                                                .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                                .border(1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                                .heightIn(min = 48.dp)
                                                .clickable { viewModel.loadStudentPortal(child.id) }
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                        ) {
                                            Text(child.full_name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Profile hero
                    student?.let { st ->
                        item {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                                    Text(st.full_name.take(1), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                                }
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(stringResource(R.string.portal_regular_student), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 8.dp, vertical = 4.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text(st.full_name, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        stringResource(R.string.portal_roll_jamaat, bn(st.roll_number ?: "-"), st.classes?.name ?: "-"),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(stringResource(R.string.portal_student_id, bn(st.student_id_code ?: "-")), color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // KPI cards
                    val present = attendanceCounts.first
                    val absent = attendanceCounts.second
                    val total = attendanceCounts.third
                    val pct = if (total > 0) present * 100 / total else 0
                    val paid = portal.total_paid
                    val due = portal.total_due
                    val latestHifz = portal.hifz_logs.firstOrNull()
                    val latestExam = portal.exam_results.firstOrNull()

                    item {
                        StudentCard(stringResource(R.string.portal_attendance_rate), Icons.Default.CalendarMonth) {
                            Text("${bn(pct.toString())}%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text(stringResource(R.string.portal_attendance_present_absent, bn(present.toString()), bn(absent.toString())), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item {
                        StudentCard(stringResource(R.string.portal_current_sabak_lessons), Icons.Default.School) {
                            Text(latestHifz?.sabak?.let { stringResource(R.string.portal_sabak_value, it) } ?: stringResource(R.string.portal_sabak_not_recorded), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            latestHifz?.let { Text(stringResource(R.string.portal_sabqi_manzil, it.sabqi ?: "-", it.manzil ?: "-"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                    item {
                        StudentCard(stringResource(R.string.portal_paid_fee), Icons.Default.CreditCard) {
                            Text(stringResource(R.string.portal_taka_amount, bn(paid.toLong().toString())), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                if (portal.fee_invoices.isEmpty()) stringResource(R.string.portal_fee_not_set)
                                else if (due > 0) stringResource(R.string.portal_current_due, bn(due.toLong().toString()))
                                else stringResource(R.string.portal_no_due_paid),
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                                color = if (due > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    item {
                        StudentCard(stringResource(R.string.portal_latest_exam_result), Icons.Default.EmojiEvents) {
                            if (latestExam != null) {
                                Text(latestExam.exam_name ?: stringResource(R.string.portal_exam), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("${latestExam.subject_name ?: ""} — ${latestExam.marks_obtained?.toInt() ?: "-"}/${latestExam.total_marks?.toInt() ?: "-"} ${latestExam.grade ?: ""}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text(stringResource(R.string.portal_awaiting_publication), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(stringResource(R.string.portal_no_exam_result_yet), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    // Quick menu
                    item {
                        Text(stringResource(R.string.portal_quick_menu), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    items(quickItemRows) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { q ->
                                Surface(
                                    Modifier.weight(1f).clickable(enabled = q.route != null) { onNavigate(q.route!!) },
                                    shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(8.dp)) {
                                            Icon(q.icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(stringResource(q.titleRes), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(stringResource(q.subRes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    if (portal.notices.isNotEmpty()) {
                        item { Text(stringResource(R.string.portal_madrasa_notice_board), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) }
                        items(portal.notices.take(5)) { n ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    n.content?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentCard(
    title: String, icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(8.dp)) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}
