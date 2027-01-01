package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.qawmierp.apk.ui.components.MadrasaLogoImage
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.PortalSkeleton
import com.qawmierp.apk.ui.navigation.Routes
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val teacherName = state.data?.teacher?.displayName ?: stringResource(R.string.dash_respected_ustad)

    LaunchedEffect(Unit) { viewModel.loadTeacherPortal() }

    val todayRoutines = remember(state.data?.routines) {
        RoutineDays.todayRoutines(state.data?.routines ?: emptyList())
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.inverseSurface,
                drawerShape = RoundedCornerShape(0.dp)
            ) {
                // Brand header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MadrasaLogoImage(
                        name = state.data?.madrasa?.name,
                        logoUrl = state.data?.madrasa?.logo_url,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.dash_app_name), color = MaterialTheme.colorScheme.inverseOnSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.dash_teacher_portal), color = MaterialTheme.colorScheme.primaryContainer, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    drawerItems.forEachIndexed { index, item ->
                        val active = index == 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable(enabled = item.route != null) {
                                    scope.launch { drawerState.close() }
                                    item.route?.takeIf { it != Routes.TEACHER_PORTAL }?.let(onNavigate)
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(item.icon, null, modifier = Modifier.size(20.dp), tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(item.labelRes),
                                modifier = Modifier.weight(1f),
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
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
                // Profile footer
                Row(
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.inverseSurface).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PersonAvatar(
                        name = teacherName,
                        photoUrl = state.data?.teacher?.photo_url,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                    Text(teacherName, color = MaterialTheme.colorScheme.inverseOnSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Text(state.data?.teacher?.designation ?: stringResource(R.string.dash_ustad), color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, null, tint = MaterialTheme.colorScheme.onSurface)
                        }
                        MadrasaLogoImage(name = state.data?.madrasa?.name, logoUrl = state.data?.madrasa?.logo_url, size = 36.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.dash_assalamu_alaikum), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(teacherName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                        PersonAvatar(name = teacherName, photoUrl = state.data?.teacher?.photo_url, size = 36.dp)
                        IconButton(onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.portal_refresh), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isOfflineCache) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(12.dp)
                        ) { Text(stringResource(R.string.dash_offline_cache), color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }
                    }
                }
                if (state.isLoading && state.data == null) {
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
                            Button(onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }) {
                                Text(stringResource(R.string.portal_retry))
                            }
                        }
                    }
                }

                val data = state.data
                // KPI cards (2 columns, as grid-cols-2 on mobile)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard(stringResource(R.string.dash_assigned_books), (data?.assigned_subjects?.size ?: 0).toString(), Icons.Default.MenuBook, Modifier.weight(1f))
                            KpiCard(stringResource(R.string.dash_todays_classes), todayRoutines.size.toString(), Icons.Default.Schedule, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard(stringResource(R.string.dash_my_classes), (data?.classes?.size ?: 0).toString(), Icons.Default.CalendarMonth, Modifier.weight(1f))
                            KpiCard(stringResource(R.string.dash_notices), (data?.notices?.size ?: 0).toString(), Icons.Default.Assignment, Modifier.weight(1f))
                        }
                    }
                }

                // Module grid header
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TrendingUp, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.dash_quick_modules), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                items(modules) { m -> ModuleCard(m, onNavigate) }

                // Notice board (actual text, not just a count)
                if (!data?.notices.isNullOrEmpty()) {
                    item {
                        Text(stringResource(R.string.dash_notice_board), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    items(data!!.notices.take(5)) { n ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(n.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                n.content?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3) }
                            }
                        }
                    }
                }

                // Today's routine (filtered to today only; weekly view is its own screen)
                if (todayRoutines.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.dash_todays_class_routine), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    items(todayRoutines) { r ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${r.start_time ?: ""} - ${r.end_time ?: ""}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                                Text(r.title, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(r.class_name ?: "-", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, icon: ImageVector, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp)) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun ModuleCard(m: Module, onNavigate: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(enabled = m.route != null) { onNavigate(m.route!!) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp)) {
                    Icon(m.icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                }
                Icon(Icons.Default.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(m.titleRes), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(m.descRes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
