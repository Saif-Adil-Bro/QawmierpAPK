package com.qawmierp.apk.ui.portal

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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.ui.navigation.Routes
import kotlinx.coroutines.launch

/** Tailwind palette values copied from the web portal (slate/emerald/indigo/...). */
object WebColors {
    val Slate50 = Color(0xFFF8FAFC)
    val Slate100 = Color(0xFFF1F5F9)
    val Slate200 = Color(0xFFE2E8F0)
    val Slate400 = Color(0xFF94A3B8)
    val Slate500 = Color(0xFF64748B)
    val Slate800 = Color(0xFF1E293B)
    val Slate900 = Color(0xFF0F172A)
    val Slate950 = Color(0xFF020617)
    val Emerald50 = Color(0xFFECFDF5)
    val Emerald300 = Color(0xFF6EE7B7)
    val Emerald600 = Color(0xFF059669)
    val Emerald700 = Color(0xFF047857)
    val Emerald400 = Color(0xFF34D399)
}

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

private val bottomItems = listOf(
    NavItem(R.string.dash_home, Icons.Default.Dashboard, Routes.TEACHER_PORTAL),
    NavItem(R.string.dash_attendance, Icons.Default.CalendarMonth, Routes.ATTENDANCE),
    NavItem(R.string.dash_hifz, Icons.Default.MenuBook, Routes.HIFZ_KITAB),
    NavItem(R.string.dash_kitabat, Icons.Default.Description, Routes.HIFZ_KITAB),
)

private data class Module(
    val titleRes: Int, val descRes: Int, val icon: ImageVector,
    val bg: Color, val fg: Color, val route: String?
)

private val modules = listOf(
    Module(R.string.dash_daily_attendance, R.string.dash_daily_attendance_desc, Icons.Default.CalendarMonth, Color(0xFFECFDF5), Color(0xFF047857), Routes.ATTENDANCE),
    Module(R.string.dash_hifz_sabak_amukhta, R.string.dash_hifz_sabak_desc, Icons.Default.MenuBook, Color(0xFFF0FDFA), Color(0xFF0F766E), Routes.HIFZ_KITAB),
    Module(R.string.dash_kitabat_diary, R.string.dash_kitabat_diary_desc, Icons.Default.Description, Color(0xFFEEF2FF), Color(0xFF4338CA), Routes.HIFZ_KITAB),
    Module(R.string.dash_students_guardians, R.string.dash_students_guardians_desc, Icons.Default.Group, Color(0xFFEFF6FF), Color(0xFF1D4ED8), Routes.STUDENTS),
    Module(R.string.dash_weekly_routine, R.string.dash_weekly_routine_desc, Icons.Default.Schedule, Color(0xFFEEF2FF), Color(0xFF4338CA), Routes.TEACHER_ROUTINE),
    Module(R.string.dash_my_leave, R.string.dash_my_leave_desc, Icons.Default.EventBusy, Color(0xFFFFFBEB), Color(0xFFB45309), Routes.TEACHER_LEAVE),
    Module(R.string.dash_assignments, R.string.dash_assignments_desc, Icons.Default.Assignment, Color(0xFFEEF2FF), Color(0xFF4338CA), Routes.TEACHER_ASSIGNMENTS),
    Module(R.string.dash_syllabus, R.string.dash_syllabus_desc, Icons.Default.MenuBook, Color(0xFFECFDF5), Color(0xFF047857), Routes.TEACHER_SYLLABUS),
    Module(R.string.dash_marks_entry, R.string.dash_marks_entry_desc, Icons.Default.Grading, Color(0xFFFFFBEB), Color(0xFFB45309), Routes.TEACHER_MARKS),
    Module(R.string.dash_noorani_progress, R.string.dash_noorani_progress_desc, Icons.Default.School, Color(0xFFF0FDFA), Color(0xFF0F766E), Routes.NOORANI_PROGRESS),
    Module(R.string.dash_gate_duty, R.string.dash_gate_duty_desc, Icons.Default.ExitToApp, Color(0xFFFFFBEB), Color(0xFFB45309), Routes.TEACHER_GATE_DUTY),
    Module(R.string.dash_messages, R.string.dash_messages_desc, Icons.Default.Chat, Color(0xFFECFDF5), Color(0xFF047857), Routes.MESSAGES),
    Module(R.string.dash_notice_board, R.string.dash_notice_board_desc, Icons.Default.Notifications, Color(0xFFFFF1F2), Color(0xFFBE123C), Routes.NOTIFICATIONS)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherPortalScreen(
    onNavigate: (String) -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.teacherState.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsState()
    val messagingUnread by viewModel.messagingUnread.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val teacherName = state.data?.teacher?.full_name ?: stringResource(R.string.dash_respected_ustad)

    LaunchedEffect(Unit) { viewModel.loadTeacherPortal() }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = WebColors.Slate950,
                drawerShape = RoundedCornerShape(0.dp)
            ) {
                // Brand header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WebColors.Slate900)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(WebColors.Emerald600),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.School, null, tint = Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.dash_app_name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(stringResource(R.string.dash_teacher_portal), color = WebColors.Emerald400, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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
                                .background(if (active) WebColors.Emerald600 else Color.Transparent)
                                .clickable(enabled = item.route != null) {
                                    scope.launch { drawerState.close() }
                                    item.route?.takeIf { it != Routes.TEACHER_PORTAL }?.let(onNavigate)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(item.icon, null, modifier = Modifier.size(18.dp), tint = if (active) Color.White else WebColors.Slate400)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(item.labelRes),
                                modifier = Modifier.weight(1f),
                                color = if (active) Color.White else WebColors.Slate400,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (item.route == Routes.MESSAGES && messagingUnread > 0) {
                                Text(
                                    if (messagingUnread > 99) "99+" else messagingUnread.toString(),
                                    color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(CircleShape).background(Color(0xFFBE123C))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (item.route == Routes.NOTIFICATIONS && unreadCount > 0) {
                                Text(
                                    if (unreadCount > 99) "99+" else unreadCount.toString(),
                                    color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(CircleShape).background(Color(0xFFBE123C))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (active) Box(Modifier.size(6.dp).clip(CircleShape).background(WebColors.Emerald300))
                        }
                    }
                }
                // Profile footer
                Column(
                    modifier = Modifier.fillMaxWidth().background(WebColors.Slate900).padding(14.dp)
                ) {
                    Text(teacherName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(state.data?.teacher?.designation ?: stringResource(R.string.dash_ustad), color = WebColors.Slate400, fontSize = 11.sp)
                }
            }
        }
    ) {
        Scaffold(
            containerColor = WebColors.Slate50,
            topBar = {
                Surface(color = Color.White, shadowElevation = 1.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, null, tint = WebColors.Slate800)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.dash_assalamu_alaikum), fontSize = 11.sp, color = WebColors.Slate500)
                            Text(teacherName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900, maxLines = 1)
                        }
                        IconButton(onClick = { onNavigate(Routes.NOTIFICATIONS) }) {
                            BadgedBox(badge = {
                                if (unreadCount > 0) {
                                    Badge { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) }
                                }
                            }) {
                                Icon(Icons.Default.Notifications, null, tint = WebColors.Slate500)
                            }
                        }
                    }
                }
            },
            bottomBar = {
                Surface(color = Color.White.copy(alpha = 0.95f), shadowElevation = 8.dp) {
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp)) {
                        bottomItems.forEachIndexed { i, item ->
                            val active = i == 0
                            val tint = if (active) WebColors.Emerald700 else WebColors.Slate500
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = item.route != null && !active) { onNavigate(item.route!!) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(8.dp))
                                        .background(if (active) WebColors.Emerald50 else Color.Transparent)
                                        .padding(4.dp)
                                ) { Icon(item.icon, null, tint = tint, modifier = Modifier.size(20.dp)) }
                                Text(stringResource(item.labelRes), fontSize = 10.sp, color = tint, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.isOfflineCache) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFBEB))
                                .padding(10.dp)
                        ) { Text(stringResource(R.string.dash_offline_cache), color = Color(0xFF78350F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
                if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }

                val data = state.data
                // KPI cards (2 columns, as grid-cols-2 on mobile)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard(stringResource(R.string.dash_assigned_books), (data?.assigned_subjects?.size ?: 0).toString(), Icons.Default.MenuBook, WebColors.Emerald50, WebColors.Emerald700, Modifier.weight(1f))
                            KpiCard(stringResource(R.string.dash_todays_classes), RoutineDays.todayRoutines(data?.routines ?: emptyList()).size.toString(), Icons.Default.Schedule, Color(0xFFEEF2FF), Color(0xFF4338CA), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard(stringResource(R.string.dash_my_classes), (data?.classes?.size ?: 0).toString(), Icons.Default.CalendarMonth, Color(0xFFF0FDFA), Color(0xFF0F766E), Modifier.weight(1f))
                            KpiCard(stringResource(R.string.dash_notices), (data?.notices?.size ?: 0).toString(), Icons.Default.Assignment, Color(0xFFFAF5FF), Color(0xFF7E22CE), Modifier.weight(1f))
                        }
                    }
                }

                // Module grid header
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TrendingUp, null, tint = WebColors.Emerald600, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.dash_quick_modules), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate800)
                    }
                }
                items(modules) { m -> ModuleCard(m, onNavigate) }

                // Notice board (actual text, not just a count)
                if (!data?.notices.isNullOrEmpty()) {
                    item {
                        Text(stringResource(R.string.dash_notice_board), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
                    }
                    items(data!!.notices.take(5)) { n ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, WebColors.Slate200)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900)
                                n.content?.let { Text(it, fontSize = 12.sp, color = WebColors.Slate500, maxLines = 3) }
                            }
                        }
                    }
                }

                // Today's routine (filtered to today only; weekly view is its own screen)
                val todayRoutines = RoutineDays.todayRoutines(data?.routines ?: emptyList())
                if (todayRoutines.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.dash_todays_class_routine), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
                    }
                    items(todayRoutines) { r ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WebColors.Slate50,
                            border = BorderStroke(1.dp, WebColors.Slate200)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${r.start_time ?: ""} - ${r.end_time ?: ""}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4338CA))
                                Text(r.title, fontWeight = FontWeight.Black, fontSize = 14.sp, color = WebColors.Slate900)
                                Text(r.class_name ?: "-", fontSize = 11.sp, color = WebColors.Slate500)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, icon: ImageVector, bg: Color, fg: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, WebColors.Slate200)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(bg).padding(10.dp)) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WebColors.Slate500)
                Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate900)
            }
        }
    }
}

@Composable
private fun ModuleCard(m: Module, onNavigate: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(enabled = m.route != null) { onNavigate(m.route!!) },
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, WebColors.Slate200)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(m.bg).padding(10.dp)) {
                    Icon(m.icon, null, tint = m.fg, modifier = Modifier.size(22.dp))
                }
                Icon(Icons.Default.ArrowForward, null, tint = WebColors.Slate400, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(m.titleRes), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(m.descRes), fontSize = 12.sp, color = WebColors.Slate500)
        }
    }
}
