package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.ui.components.HeroAmberPill
import com.qawmierp.apk.ui.components.HeroChip
import com.qawmierp.apk.ui.components.MadrasaLogoImage
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.PortalSkeleton
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiDrawerItem
import com.qawmierp.apk.ui.components.QawmiHeaderIconButton
import com.qawmierp.apk.ui.components.QawmiHeroCard
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.RoutineCarousel
import com.qawmierp.apk.ui.navigation.Routes
import com.qawmierp.apk.ui.theme.QawmiPalette
import kotlinx.coroutines.launch

private data class NavItem(val labelRes: Int, val icon: ImageVector, val route: String?)

private val drawerItems = listOf(
    NavItem(R.string.dash_teacher_dashboard, Icons.Default.Dashboard, Routes.TEACHER_PORTAL),
    NavItem(R.string.dash_daily_attendance, Icons.Default.CalendarMonth, Routes.ATTENDANCE),
    NavItem(R.string.dash_hifz_sabak_amukhta, Icons.Default.MenuBook, Routes.HIFZ_KITAB),
    NavItem(R.string.dash_kitabat_diary, Icons.Default.Description, Routes.HIFZ_KITAB),
    NavItem(R.string.dash_students_contact, Icons.Default.Group, Routes.STUDENTS),
    NavItem(R.string.dash_weekly_routine, Icons.Default.Schedule, Routes.TEACHER_ROUTINE),
    NavItem(R.string.dash_my_leave, Icons.Default.EventBusy, Routes.TEACHER_LEAVE),
    NavItem(R.string.dash_assignments, Icons.Default.Assignment, Routes.TEACHER_ASSIGNMENTS),
    NavItem(R.string.dash_syllabus, Icons.Default.MenuBook, Routes.TEACHER_SYLLABUS),
    NavItem(R.string.dash_marks_entry, Icons.Default.Grading, Routes.TEACHER_MARKS),
    NavItem(R.string.dash_noorani_progress, Icons.Default.School, Routes.NOORANI_PROGRESS),
    NavItem(R.string.dash_gate_duty, Icons.Default.ExitToApp, Routes.TEACHER_GATE_DUTY),
    NavItem(R.string.dash_messages, Icons.Default.Chat, Routes.MESSAGES),
    NavItem(R.string.dash_notice_board, Icons.Default.Notifications, Routes.NOTIFICATIONS),
    NavItem(R.string.dash_my_profile_salary, Icons.Default.Person, Routes.SETTINGS)
)

private data class Module(
    val titleRes: Int, val descRes: Int, val icon: ImageVector,
    val route: String?
)

private val modules = listOf(
    Module(R.string.dash_daily_attendance, R.string.dash_daily_attendance_desc, Icons.Default.CalendarMonth, Routes.ATTENDANCE),
    Module(R.string.dash_hifz_sabak_amukhta, R.string.dash_hifz_sabak_desc, Icons.Default.MenuBook, Routes.HIFZ_KITAB),
    Module(R.string.dash_kitabat_diary, R.string.dash_kitabat_diary_desc, Icons.Default.Description, Routes.HIFZ_KITAB),
    Module(R.string.dash_students_guardians, R.string.dash_students_guardians_desc, Icons.Default.Group, Routes.STUDENTS),
    Module(R.string.dash_weekly_routine, R.string.dash_weekly_routine_desc, Icons.Default.Schedule, Routes.TEACHER_ROUTINE),
    Module(R.string.dash_my_leave, R.string.dash_my_leave_desc, Icons.Default.EventBusy, Routes.TEACHER_LEAVE),
    Module(R.string.dash_assignments, R.string.dash_assignments_desc, Icons.Default.Assignment, Routes.TEACHER_ASSIGNMENTS),
    Module(R.string.dash_syllabus, R.string.dash_syllabus_desc, Icons.Default.MenuBook, Routes.TEACHER_SYLLABUS),
    Module(R.string.dash_marks_entry, R.string.dash_marks_entry_desc, Icons.Default.Grading, Routes.TEACHER_MARKS),
    Module(R.string.dash_noorani_progress, R.string.dash_noorani_progress_desc, Icons.Default.School, Routes.NOORANI_PROGRESS),
    Module(R.string.dash_gate_duty, R.string.dash_gate_duty_desc, Icons.Default.ExitToApp, Routes.TEACHER_GATE_DUTY),
    Module(R.string.dash_messages, R.string.dash_messages_desc, Icons.Default.Chat, Routes.MESSAGES),
    Module(R.string.dash_notice_board, R.string.dash_notice_board_desc, Icons.Default.Notifications, Routes.NOTIFICATIONS)
)


private val moduleTints = listOf(
    QawmiTint.Emerald, QawmiTint.Teal, QawmiTint.Indigo, QawmiTint.Sky,
    QawmiTint.Violet, QawmiTint.Rose, QawmiTint.Cyan, QawmiTint.Orange,
    QawmiTint.Amber, QawmiTint.Emerald, QawmiTint.Teal, QawmiTint.Sky,
    QawmiTint.Amber
)

private fun bnNum(n: Int): String =
    n.toString().map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

/**
 * Teacher home in the template design system (2027-01-01): gradient
 * hero, running-routine carousel, KPI bento and 2-column tinted module
 * menu — same system as the guardian portal. Data/routes unchanged.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeacherPortalScreen(
    onNavigate: (String) -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.teacherState.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val messagingUnread by viewModel.messagingUnread.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val teacherName = state.data?.teacher?.displayName
        ?: stringResource(R.string.dash_respected_ustad)

    LaunchedEffect(Unit) { viewModel.loadTeacherPortal() }

    val todayRoutines = remember(state.data?.routines) {
        RoutineDays.todayRoutines(state.data?.routines ?: emptyList())
    }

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
                    MadrasaLogoImage(
                        name = state.data?.madrasa?.name,
                        logoUrl = state.data?.madrasa?.logo_url,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.dash_app_name),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            stringResource(R.string.dash_teacher_portal),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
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
                        photoUrl = state.data?.teacher?.photo_url,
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
                            state.data?.teacher?.designation
                                ?: stringResource(R.string.dash_ustad),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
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
                            MadrasaLogoImage(
                                name = state.data?.madrasa?.name,
                                logoUrl = state.data?.madrasa?.logo_url,
                                size = 36.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.dash_teacher_portal),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    teacherName,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                if (state.isLoading && state.data == null) {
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

                val data = state.data

                // ---- Teacher hero (template gradient + pattern) ----
                item {
                    QawmiHeroCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(QawmiPalette.Brand100, Color.White)
                                        )
                                    )
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PersonAvatar(
                                    name = teacherName,
                                    photoUrl = data?.teacher?.photo_url,
                                    size = 62.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    containerColor = QawmiPalette.Brand50,
                                    contentColor = QawmiPalette.Brand800
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                HeroAmberPill(
                                    data?.teacher?.designation
                                        ?: stringResource(R.string.dash_ustad)
                                )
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
                    }
                }

                // ---- Running routine carousel ----
                if (todayRoutines.isNotEmpty()) {
                    item {
                        RoutineCarousel(
                            routines = todayRoutines,
                            onViewAll = { onNavigate(Routes.TEACHER_ROUTINE) }
                        )
                    }
                }

                // ---- KPI bento 2x2 ----
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QawmiSectionHeader(
                            title = stringResource(R.string.portal_overview_progress)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TeacherKpi(
                                label = stringResource(R.string.dash_assigned_books),
                                value = bnNum(data?.assigned_subjects?.size ?: 0),
                                icon = Icons.Default.MenuBook,
                                tint = QawmiTint.Teal,
                                modifier = Modifier.weight(1f)
                            )
                            TeacherKpi(
                                label = stringResource(R.string.dash_todays_classes),
                                value = bnNum(todayRoutines.size),
                                icon = Icons.Default.Schedule,
                                tint = QawmiTint.Emerald,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TeacherKpi(
                                label = stringResource(R.string.dash_my_classes),
                                value = bnNum(data?.classes?.size ?: 0),
                                icon = Icons.Default.CalendarMonth,
                                tint = QawmiTint.Indigo,
                                modifier = Modifier.weight(1f)
                            )
                            TeacherKpi(
                                label = stringResource(R.string.dash_notices),
                                value = bnNum(data?.notices?.size ?: 0),
                                icon = Icons.Default.Assignment,
                                tint = QawmiTint.Amber,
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
                            val tint = moduleTints[
                                modules.indexOf(m) % moduleTints.size
                            ]
                            QawmiCard(
                                modifier = Modifier.weight(1f),
                                onClick = m.route?.let { route -> { onNavigate(route) } }
                            ) {
                                QawmiIconTile(m.icon, tint)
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

                if (!data?.notices.isNullOrEmpty()) {
                    item {
                        QawmiSectionHeader(
                            title = stringResource(R.string.dash_notice_board),
                            icon = Icons.Default.Notifications,
                            iconTint = QawmiTint.Amber
                        )
                    }
                    items(data!!.notices.take(5)) { n ->
                        QawmiCard {
                            Text(
                                n.title,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            n.content?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3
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
private fun TeacherKpi(
    label: String,
    value: String,
    icon: ImageVector,
    tint: QawmiTint,
    modifier: Modifier = Modifier
) {
    QawmiCard(modifier = modifier) {
        QawmiIconTile(icon, tint)
        Text(
            label,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            value,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
