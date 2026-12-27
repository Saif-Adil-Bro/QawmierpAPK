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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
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

private data class NavItem(val label: String, val icon: ImageVector, val route: String?)

private val drawerItems = listOf(
    NavItem("শিক্ষক ড্যাশবোর্ড", Icons.Default.Dashboard, Routes.TEACHER_PORTAL),
    NavItem("দৈনিক হাজিরা গ্রহণ", Icons.Default.CalendarMonth, Routes.ATTENDANCE),
    NavItem("হিফজ সবক ও আমুখতা", Icons.Default.MenuBook, Routes.HIFZ_KITAB),
    NavItem("কিতাবাত ও পাঠ ডায়েরি", Icons.Default.Description, Routes.HIFZ_KITAB),
    NavItem("শিক্ষার্থী ও যোগাযোগ", Icons.Default.Group, Routes.STUDENTS),
    NavItem("সাপ্তাহিক ক্লাস রুটিন", Icons.Default.Schedule, Routes.TEACHER_ROUTINE),
    NavItem("আমার ছুটির আবেদন", Icons.Default.EventBusy, Routes.TEACHER_LEAVE),
    NavItem("অ্যাসাইনমেন্ট", Icons.Default.Assignment, Routes.TEACHER_ASSIGNMENTS),
    NavItem("সিলেবাস", Icons.Default.MenuBook, Routes.TEACHER_SYLLABUS),
    NavItem("নম্বর এন্ট্রি", Icons.Default.Grading, Routes.TEACHER_MARKS),
    NavItem("নূরানী অগ্রগতি", Icons.Default.School, Routes.NOORANI_PROGRESS),
    NavItem("গেট ডিউটি", Icons.Default.ExitToApp, Routes.TEACHER_GATE_DUTY),
    NavItem("বার্তা", Icons.Default.Chat, Routes.MESSAGES),
    NavItem("মাদরাসা নোটিশ বোর্ড", Icons.Default.Notifications, Routes.NOTIFICATIONS),
    NavItem("আমার প্রোফাইল ও বেতন", Icons.Default.Person, Routes.SETTINGS)
)

private val bottomItems = listOf(
    NavItem("হোম", Icons.Default.Dashboard, Routes.TEACHER_PORTAL),
    NavItem("হাজিরা", Icons.Default.CalendarMonth, Routes.ATTENDANCE),
    NavItem("হিফজ", Icons.Default.MenuBook, Routes.HIFZ_KITAB),
    NavItem("কিতাবাত", Icons.Default.Description, Routes.HIFZ_KITAB),
)

private data class Module(
    val title: String, val desc: String, val icon: ImageVector,
    val bg: Color, val fg: Color, val route: String?
)

private val modules = listOf(
    Module("দৈনিক হাজিরা গ্রহণ", "জামাতভিত্তিক উপস্থিতি ও অনুপস্থিতি রেকর্ড করুন।", Icons.Default.CalendarMonth, Color(0xFFECFDF5), Color(0xFF047857), Routes.ATTENDANCE),
    Module("হিফজ সবক ও আমুখতা", "সবক, সবকি ও আমুখতা ট্র্যাকিং ও মূল্যায়ন দিন।", Icons.Default.MenuBook, Color(0xFFF0FDFA), Color(0xFF0F766E), Routes.HIFZ_KITAB),
    Module("কিতাবাত ও পাঠ ডায়েরি", "দৈনিক পঠিত কিতাব ও পৃষ্ঠা আপডেট করুন।", Icons.Default.Description, Color(0xFFEEF2FF), Color(0xFF4338CA), Routes.HIFZ_KITAB),
    Module("শিক্ষার্থী ও অভিভাবক তালিকা", "শিক্ষার্থীর তথ্য ও অভিভাবকের নম্বরে কল/বার্তা।", Icons.Default.Group, Color(0xFFEFF6FF), Color(0xFF1D4ED8), Routes.STUDENTS),
    Module("সাপ্তাহিক ক্লাস রুটিন", "সপ্তাহের সব দিনের ক্লাসের সময়সূচি দেখুন।", Icons.Default.Schedule, Color(0xFFEEF2FF), Color(0xFF4338CA), Routes.TEACHER_ROUTINE),
    Module("আমার ছুটির আবেদন", "ছুটির আবেদন করুন ও অবস্থা দেখুন।", Icons.Default.EventBusy, Color(0xFFFFFBEB), Color(0xFFB45309), Routes.TEACHER_LEAVE),
    Module("অ্যাসাইনমেন্ট", "জামাত বা শিক্ষার্থীর জন্য অ্যাসাইনমেন্ট তৈরি ও সম্পাদনা করুন।", Icons.Default.Assignment, Color(0xFFEEF2FF), Color(0xFF4338CA), Routes.TEACHER_ASSIGNMENTS),
    Module("সিলেবাস", "জামাত ও বিষয়ভিত্তিক সিলেবাস তৈরি ও সম্পাদনা করুন।", Icons.Default.MenuBook, Color(0xFFECFDF5), Color(0xFF047857), Routes.TEACHER_SYLLABUS),
    Module("নম্বর এন্ট্রি", "পরীক্ষার নম্বর এন্ট্রি ও সম্পাদনা করুন।", Icons.Default.Grading, Color(0xFFFFFBEB), Color(0xFFB45309), Routes.TEACHER_MARKS),
    Module("নূরানী অগ্রগতি", "তখতি ও মাখরাজ অগ্রগতি দেখুন ও হালনাগাদ করুন।", Icons.Default.School, Color(0xFFF0FDFA), Color(0xFF0F766E), Routes.NOORANI_PROGRESS),
    Module("গেট ডিউটি", "আজকের গেট পাস দেখুন, নতুন পাস তৈরি ও চেক-আউট করুন।", Icons.Default.ExitToApp, Color(0xFFFFFBEB), Color(0xFFB45309), Routes.TEACHER_GATE_DUTY),
    Module("বার্তা", "অভিভাবকদের বার্তা দেখুন ও উত্তর দিন।", Icons.Default.Chat, Color(0xFFECFDF5), Color(0xFF047857), Routes.MESSAGES),
    Module("মাদরাসা নোটিশ বোর্ড", "মাদরাসার দাপ্তরিক ঘোষণা ও ছুটি সংক্রান্ত নোটিশ।", Icons.Default.Notifications, Color(0xFFFFF1F2), Color(0xFFBE123C), Routes.NOTIFICATIONS)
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
    val teacherName = state.data?.teacher?.full_name ?: "মুহতারাম উস্তাদ"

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
                        Text("কওমি ইআরপি", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("শিক্ষক পোর্টাল", color = WebColors.Emerald400, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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
                                item.label,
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
                    Text(state.data?.teacher?.designation ?: "উস্তাদ", color = WebColors.Slate400, fontSize = 11.sp)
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
                            Text("আসসালামু আলাইকুম", fontSize = 11.sp, color = WebColors.Slate500)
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
                                Text(item.label, fontSize = 10.sp, color = tint, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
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
                        ) { Text("অফলাইন ক্যাশ থেকে তথ্য দেখানো হচ্ছে", color = Color(0xFF78350F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
                if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }

                val data = state.data
                // KPI cards (2 columns, as grid-cols-2 on mobile)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard("বরাদ্দকৃত কিতাব", (data?.assigned_subjects?.size ?: 0).toString(), Icons.Default.MenuBook, WebColors.Emerald50, WebColors.Emerald700, Modifier.weight(1f))
                            KpiCard("আজকের ক্লাস", RoutineDays.todayRoutines(data?.routines ?: emptyList()).size.toString(), Icons.Default.Schedule, Color(0xFFEEF2FF), Color(0xFF4338CA), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard("আমার জামাত", (data?.classes?.size ?: 0).toString(), Icons.Default.CalendarMonth, Color(0xFFF0FDFA), Color(0xFF0F766E), Modifier.weight(1f))
                            KpiCard("নোটিশ", (data?.notices?.size ?: 0).toString(), Icons.Default.Assignment, Color(0xFFFAF5FF), Color(0xFF7E22CE), Modifier.weight(1f))
                        }
                    }
                }

                // Module grid header
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TrendingUp, null, tint = WebColors.Emerald600, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("দ্রুত কাজের মডিউল", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate800)
                    }
                }
                items(modules) { m -> ModuleCard(m, onNavigate) }

                // Notice board (actual text, not just a count)
                if (!data?.notices.isNullOrEmpty()) {
                    item {
                        Text("মাদরাসা নোটিশ বোর্ড", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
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
                        Text("আজকের ক্লাস রুটিন", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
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
            Text(m.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
            Spacer(Modifier.height(4.dp))
            Text(m.desc, fontSize = 12.sp, color = WebColors.Slate500)
        }
    }
}
