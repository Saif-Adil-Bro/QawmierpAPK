package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.ui.components.AttendanceRing
import com.qawmierp.apk.ui.components.HeroAmberPill
import com.qawmierp.apk.ui.components.HeroChip
import com.qawmierp.apk.ui.components.MadrasaIdentityBlock
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.PortalSkeleton
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiDrawerItem
import com.qawmierp.apk.ui.components.QawmiHeaderIconButton
import com.qawmierp.apk.ui.components.QawmiHeroCard
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSecondaryButton
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.RoutineCarousel
import com.qawmierp.apk.ui.navigation.Routes
import com.qawmierp.apk.ui.theme.QawmiPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NavItem(val labelRes: Int, val icon: ImageVector, val route: String?)

private val drawerItems = listOf(
    NavItem(R.string.dash_teacher_dashboard, Icons.Default.Dashboard, Routes.TEACHER_PORTAL),
    NavItem(R.string.dash_daily_attendance, Icons.Default.CalendarMonth, Routes.ATTENDANCE),
    NavItem(R.string.teacher_scan_hajira, Icons.Default.QrCodeScanner, Routes.TEACHER_SCAN_ATTENDANCE),
    NavItem(R.string.dash_hifz_sabak_amukhta, Icons.Default.MenuBook, Routes.HIFZ_KITAB),
    NavItem(R.string.dash_kitabat_diary, Icons.Default.Description, Routes.HIFZ_KITAB),
    NavItem(R.string.dash_students_contact, Icons.Default.Group, Routes.STUDENTS),
    NavItem(R.string.dash_weekly_routine, Icons.Default.Schedule, Routes.TEACHER_ROUTINE),
    NavItem(R.string.dash_marks_entry, Icons.Default.Grading, Routes.TEACHER_MARKS),
    NavItem(R.string.teacher_marks_summary, Icons.Default.Assessment, Routes.TEACHER_MARKS_SUMMARY),
    NavItem(R.string.teacher_exam_routine, Icons.Default.EventNote, Routes.TEACHER_EXAM_ROUTINE),
    NavItem(R.string.dash_my_leave, Icons.Default.EventBusy, Routes.TEACHER_LEAVE),
    NavItem(R.string.dash_assignments, Icons.Default.Assignment, Routes.TEACHER_ASSIGNMENTS),
    NavItem(R.string.dash_syllabus, Icons.Default.MenuBook, Routes.TEACHER_SYLLABUS),
    NavItem(R.string.dash_noorani_progress, Icons.Default.School, Routes.NOORANI_PROGRESS),
    NavItem(R.string.dash_gate_duty, Icons.Default.ExitToApp, Routes.TEACHER_GATE_DUTY),
    NavItem(R.string.dash_messages, Icons.Default.Chat, Routes.MESSAGES),
    NavItem(R.string.dash_notice_board, Icons.Default.Campaign, Routes.TEACHER_NOTICES),
    NavItem(R.string.portal_notifications, Icons.Default.Notifications, Routes.NOTIFICATIONS),
    NavItem(R.string.dash_my_profile_salary, Icons.Default.Person, Routes.SETTINGS)
)

private data class Module(
    val titleRes: Int, val descRes: Int, val icon: ImageVector,
    val route: String?, val tint: QawmiTint
)

private val modules = listOf(
    Module(R.string.dash_daily_attendance, R.string.dash_daily_attendance_desc, Icons.Default.CalendarMonth, Routes.ATTENDANCE, QawmiTint.Emerald),
    Module(R.string.teacher_scan_hajira, R.string.teacher_scan_hajira_desc, Icons.Default.QrCodeScanner, Routes.TEACHER_SCAN_ATTENDANCE, QawmiTint.Teal),
    Module(R.string.dash_hifz_sabak_amukhta, R.string.dash_hifz_sabak_desc, Icons.Default.MenuBook, Routes.HIFZ_KITAB, QawmiTint.Cyan),
    Module(R.string.dash_kitabat_diary, R.string.dash_kitabat_diary_desc, Icons.Default.Description, Routes.HIFZ_KITAB, QawmiTint.Indigo),
    Module(R.string.dash_students_guardians, R.string.dash_students_guardians_desc, Icons.Default.Group, Routes.STUDENTS, QawmiTint.Sky),
    Module(R.string.dash_weekly_routine, R.string.dash_weekly_routine_desc, Icons.Default.Schedule, Routes.TEACHER_ROUTINE, QawmiTint.Violet),
    Module(R.string.dash_marks_entry, R.string.dash_marks_entry_desc, Icons.Default.Grading, Routes.TEACHER_MARKS, QawmiTint.Amber),
    Module(R.string.teacher_marks_summary, R.string.teacher_marks_summary_desc, Icons.Default.Assessment, Routes.TEACHER_MARKS_SUMMARY, QawmiTint.Orange),
    Module(R.string.teacher_exam_routine, R.string.teacher_exam_routine_desc, Icons.Default.EventNote, Routes.TEACHER_EXAM_ROUTINE, QawmiTint.Indigo),
    Module(R.string.dash_my_leave, R.string.dash_my_leave_desc, Icons.Default.EventBusy, Routes.TEACHER_LEAVE, QawmiTint.Rose),
    Module(R.string.dash_assignments, R.string.dash_assignments_desc, Icons.Default.Assignment, Routes.TEACHER_ASSIGNMENTS, QawmiTint.Cyan),
    Module(R.string.dash_syllabus, R.string.dash_syllabus_desc, Icons.Default.MenuBook, Routes.TEACHER_SYLLABUS, QawmiTint.Orange),
    Module(R.string.dash_noorani_progress, R.string.dash_noorani_progress_desc, Icons.Default.School, Routes.NOORANI_PROGRESS, QawmiTint.Emerald),
    Module(R.string.dash_gate_duty, R.string.dash_gate_duty_desc, Icons.Default.ExitToApp, Routes.TEACHER_GATE_DUTY, QawmiTint.Teal),
    Module(R.string.dash_messages, R.string.dash_messages_desc, Icons.Default.Chat, Routes.MESSAGES, QawmiTint.Sky),
    Module(R.string.dash_notice_board, R.string.dash_notice_board_desc, Icons.Default.Campaign, Routes.TEACHER_NOTICES, QawmiTint.Amber)
)

private fun bnNum(n: Int): String =
    n.toString().map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

/**
 * Teacher home in the guardian-portal template design system:
 * madrasa logo/name/address marquee, teacher hero card (photo/name/designation
 * + Scan Hajira CTA), today's running-routine carousel, attendance & pending
 * KPI bento (total students, present/absent, pending marks/leave/attendance),
 * offline attendance pending badge & retry, and 2-column tinted module grid.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeacherPortalScreen(
    onNavigate: (String) -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.teacherState.collectAsStateWithLifecycle()
    val sessionUser by viewModel.sessionUser.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val messagingUnread by viewModel.messagingUnread.collectAsStateWithLifecycle()
    val pendingAttendanceCount by viewModel.pendingAttendanceCount.collectAsStateWithLifecycle()
    val attendanceSyncError by viewModel.attendanceSyncError.collectAsStateWithLifecycle()
    val isSyncingAttendance by viewModel.isSyncingAttendance.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val data = state.data
    val madrasa = data?.resolvedMadrasa ?: state.sessionMadrasa
    val teacher = data?.resolvedTeacher
    val teacherName = teacher?.displayName?.takeIf { it.isNotBlank() }
        ?: sessionUser?.full_name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.dash_respected_ustad)
    val teacherPhoto = teacher?.photo_url?.takeIf { it.isNotBlank() }
        ?: sessionUser?.photo_url?.takeIf { it.isNotBlank() }
    val teacherDesignation = teacher?.designation?.takeIf { it.isNotBlank() }
        ?: sessionUser?.designation?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.dash_ustad)

    val todayYmd = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    LaunchedEffect(Unit) { viewModel.loadTeacherPortal() }

    val todayRoutines = remember(data?.home?.today_routine, data?.today_routine, data?.routines) {
        RoutineDays.resolveTeacherTodayRoutines(
            homeTodayRoutine = data?.home?.today_routine,
            topLevelTodayRoutine = data?.today_routine,
            allRoutines = data?.routines ?: emptyList()
        )
    }
    val kpi = remember(data, todayYmd) { data?.resolvedKpi(todayYmd) }
    val pending = remember(data, todayYmd) { data?.resolvedPending(todayYmd) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxWidth(0.8f).widthIn(max = 300.dp),
                drawerContainerColor = MaterialTheme.colorScheme.inverseSurface,
                drawerShape = RoundedCornerShape(0.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MadrasaIdentityBlock(
                        madrasaName = madrasa?.name,
                        madrasaAddress = madrasa?.address,
                        madrasaLogoUrl = madrasa?.logo_url,
                        fallbackTitle = stringResource(R.string.dash_app_name),
                        fallbackSubtitle = stringResource(R.string.dash_teacher_portal),
                        logoSize = 40.dp,
                        subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    QawmiHeaderIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = null,
                        onClick = { scope.launch { drawerState.close() } }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    drawerItems.forEachIndexed { index, item ->
                        QawmiDrawerItem(
                            icon = item.icon,
                            label = stringResource(item.labelRes),
                            active = index == 0,
                            badgeCount = when (item.route) {
                                Routes.MESSAGES -> messagingUnread
                                Routes.NOTIFICATIONS -> unreadCount
                                Routes.ATTENDANCE -> pendingAttendanceCount
                                else -> 0
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                item.route?.takeIf { it != Routes.TEACHER_PORTAL }
                                    ?.let(onNavigate)
                            }
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PersonAvatar(
                        name = teacherName,
                        photoUrl = teacherPhoto,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            teacherName,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            teacherDesignation,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QawmiHeaderIconButton(
                                icon = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.portal_open_menu),
                                onClick = { scope.launch { drawerState.open() } }
                            )
                            Spacer(Modifier.width(4.dp))
                            MadrasaIdentityBlock(
                                madrasaName = madrasa?.name,
                                madrasaAddress = madrasa?.address,
                                madrasaLogoUrl = madrasa?.logo_url,
                                fallbackTitle = stringResource(R.string.dash_teacher_portal),
                                fallbackSubtitle = teacherName,
                                logoSize = 36.dp,
                                modifier = Modifier.weight(1f)
                            )
                            QawmiHeaderIconButton(
                                icon = Icons.Default.Notifications,
                                contentDescription = stringResource(R.string.portal_notifications),
                                onClick = { onNavigate(Routes.NOTIFICATIONS) },
                                badgeCount = unreadCount
                            )
                            QawmiHeaderIconButton(
                                icon = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.portal_refresh),
                                onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (state.isOfflineCache) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(12.dp)
                        ) {
                            Text(
                                stringResource(R.string.dash_offline_cache),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Offline pending attendance badge + manual retry
                if (pendingAttendanceCount > 0) {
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
                                            bnNum(pendingAttendanceCount)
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
                                    text = if (isSyncingAttendance) {
                                        stringResource(R.string.teacher_syncing)
                                    } else {
                                        stringResource(R.string.teacher_sync_now)
                                    },
                                    enabled = !isSyncingAttendance,
                                    onClick = { viewModel.retryPendingAttendance() }
                                )
                            }
                        }
                    }
                }

                // Offline attendance sync failure banner (never dropped silently)
                attendanceSyncError?.let { syncErr ->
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
                                if (pendingAttendanceCount > 0) {
                                    QawmiPrimaryButton(
                                        text = stringResource(R.string.portal_retry),
                                        enabled = !isSyncingAttendance,
                                        onClick = { viewModel.retryPendingAttendance() }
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

                if (state.isLoading && data == null) {
                    item { PortalSkeleton() }
                } else if (state.isLoading) {
                    item {
                        LinearProgressIndicator(
                            Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                state.error?.let { err ->
                    item {
                        QawmiCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ) {
                            Text(
                                err,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            QawmiPrimaryButton(
                                text = stringResource(R.string.portal_retry),
                                onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }
                            )
                        }
                    }
                }

                // ---- Teacher hero (template gradient + diamond pattern) ----
                item {
                    QawmiHeroCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(QawmiPalette.Brand100, Color.White)
                                        )
                                    )
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PersonAvatar(
                                    name = teacherName,
                                    photoUrl = teacherPhoto,
                                    size = 62.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    containerColor = QawmiPalette.Brand50,
                                    contentColor = QawmiPalette.Brand800
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                HeroAmberPill(teacherDesignation)
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    teacherName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    lineHeight = 25.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    HeroChip(
                                        stringResource(R.string.dash_my_classes) +
                                            ": " + bnNum(data?.classes?.size ?: 0)
                                    )
                                    HeroChip(
                                        stringResource(R.string.dash_assigned_books) +
                                            ": " + bnNum(data?.assigned_subjects?.size ?: 0)
                                    )
                                    HeroChip(
                                        stringResource(R.string.dash_todays_classes) +
                                            ": " + bnNum(todayRoutines.size)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { onNavigate(Routes.TEACHER_SCAN_ATTENDANCE) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                stringResource(R.string.teacher_scan_hajira),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // ---- Today's running routine carousel ----
                if (todayRoutines.isNotEmpty()) {
                    item {
                        RoutineCarousel(
                            routines = todayRoutines,
                            onViewAll = { onNavigate(Routes.TEACHER_ROUTINE) }
                        )
                    }
                } else if (data != null) {
                    item {
                        QawmiCard(onClick = { onNavigate(Routes.TEACHER_ROUTINE) }) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                QawmiIconTile(Icons.Default.Schedule, QawmiTint.Teal)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        stringResource(R.string.portal_running_routine),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        stringResource(R.string.teacher_no_classes_today),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    stringResource(R.string.portal_view_all),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // ---- KPI bento: Total students, Present/Absent, Pending (Marks/Leave/Attendance) ----
                item {
                    val totalStudents = kpi?.total_students ?: data?.students?.size ?: 0
                    val present = kpi?.present ?: 0
                    val absent = kpi?.absent ?: 0
                    val pct = kpi?.attendance_percentage
                    val unmarked = pending?.attendance_unmarked ?: kpi?.unmarked ?: 0
                    val marksPending = pending?.marks_entry_pending ?: 0
                    val leavePending = pending?.leave_pending ?: 0

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QawmiSectionHeader(
                            title = stringResource(R.string.portal_overview_progress)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Total Students
                            QawmiCard(
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(Routes.STUDENTS) }
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QawmiIconTile(Icons.Default.People, QawmiTint.Indigo)
                                    QawmiBadge(
                                        text = stringResource(
                                            R.string.teacher_classes_count_badge,
                                            bnNum(data?.classes?.size ?: 0)
                                        ),
                                        tint = QawmiTint.Indigo
                                    )
                                }
                                TeacherKpiLabel(stringResource(R.string.teacher_kpi_total_students))
                                TeacherKpiValue(bnNum(totalStudents))
                                TeacherKpiSub(
                                    stringResource(R.string.dash_todays_classes) +
                                        ": " + bnNum(todayRoutines.size) +
                                        " • " + stringResource(R.string.dash_notices) +
                                        ": " + bnNum(data?.notices?.size ?: 0)
                                )
                            }

                            // Today's Attendance (Present / Absent + Ring)
                            QawmiCard(
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(Routes.ATTENDANCE) }
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QawmiIconTile(Icons.Default.FactCheck, QawmiTint.Emerald)
                                    AttendanceRing(progress = (pct ?: 0) / 100f)
                                }
                                TeacherKpiLabel(stringResource(R.string.teacher_kpi_today_attendance))
                                TeacherKpiValue(
                                    pct?.let { "${bnNum(it)}%" }
                                        ?: "${bnNum(present)}/${bnNum(totalStudents)}"
                                )
                                TeacherKpiSub(
                                    stringResource(
                                        R.string.teacher_kpi_present_absent,
                                        bnNum(present),
                                        bnNum(absent)
                                    )
                                )
                            }
                        }

                        // Pending tasks row: Attendance unmarked / Marks pending / Leave pending
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TeacherPendingKpi(
                                label = stringResource(R.string.teacher_kpi_pending_attendance),
                                value = bnNum(unmarked),
                                icon = Icons.Default.PendingActions,
                                tint = if (unmarked > 0) QawmiTint.Amber else QawmiTint.Emerald,
                                onClick = { onNavigate(Routes.ATTENDANCE) },
                                modifier = Modifier.weight(1f)
                            )
                            TeacherPendingKpi(
                                label = stringResource(R.string.teacher_kpi_pending_marks),
                                value = bnNum(marksPending),
                                icon = Icons.Default.Grading,
                                tint = if (marksPending > 0) QawmiTint.Orange else QawmiTint.Emerald,
                                onClick = { onNavigate(Routes.TEACHER_MARKS_SUMMARY) },
                                modifier = Modifier.weight(1f)
                            )
                            TeacherPendingKpi(
                                label = stringResource(R.string.teacher_kpi_pending_leave),
                                value = bnNum(leavePending),
                                icon = Icons.Default.EventBusy,
                                tint = if (leavePending > 0) QawmiTint.Rose else QawmiTint.Teal,
                                onClick = { onNavigate(Routes.TEACHER_LEAVE) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // ---- Module quick menu 2-col tinted ----
                item {
                    QawmiSectionHeader(
                        title = stringResource(R.string.dash_quick_modules),
                        icon = Icons.Default.TrendingUp,
                        action = {
                            Text(
                                stringResource(
                                    R.string.portal_services_count,
                                    bnNum(modules.size)
                                ),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
                items(modules.chunked(2)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { m ->
                            QawmiCard(
                                modifier = Modifier.weight(1f),
                                onClick = m.route?.let { route -> { onNavigate(route) } }
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QawmiIconTile(m.icon, m.tint)
                                    if (m.route == Routes.ATTENDANCE && pendingAttendanceCount > 0) {
                                        QawmiBadge(
                                            text = bnNum(pendingAttendanceCount),
                                            tint = QawmiTint.Amber
                                        )
                                    } else if (m.route == Routes.MESSAGES && messagingUnread > 0) {
                                        QawmiBadge(
                                            text = bnNum(messagingUnread),
                                            tint = QawmiTint.Rose
                                        )
                                    }
                                }
                                Text(
                                    stringResource(m.titleRes),
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    stringResource(m.descRes),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // ---- Notice preview with class_name & link to dedicated notice screen ----
                if (!data?.notices.isNullOrEmpty()) {
                    item {
                        QawmiSectionHeader(
                            title = stringResource(R.string.dash_notice_board),
                            icon = Icons.Default.Campaign,
                            iconTint = QawmiTint.Amber,
                            action = {
                                TextButton(
                                    onClick = { onNavigate(Routes.TEACHER_NOTICES) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.portal_view_all),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        )
                    }
                    items(data!!.notices.take(3)) { n ->
                        QawmiCard(onClick = { onNavigate(Routes.TEACHER_NOTICES) }) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    n.title,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                n.class_name?.takeIf { it.isNotBlank() }?.let { cls ->
                                    Spacer(Modifier.width(8.dp))
                                    QawmiBadge(cls, tint = QawmiTint.Emerald)
                                }
                            }
                            n.content?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherKpiLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun TeacherKpiValue(text: String) {
    Text(
        text = text,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
    )
}

@Composable
private fun TeacherKpiSub(text: String) {
    Text(
        text = text,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun TeacherPendingKpi(
    label: String,
    value: String,
    icon: ImageVector,
    tint: QawmiTint,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    QawmiCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        QawmiIconTile(icon, tint, size = 28.dp, iconSize = 15.dp)
        Text(
            text = value,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
