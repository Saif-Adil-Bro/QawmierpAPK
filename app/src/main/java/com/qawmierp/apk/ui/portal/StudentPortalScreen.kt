package com.qawmierp.apk.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.ui.navigation.Routes
import kotlinx.coroutines.launch

private data class SNav(val label: String, val icon: ImageVector, val route: String?)

// Mirrors web PortalNav.tsx
private val studentDrawer = listOf(
    SNav("ড্যাশবোর্ড ও ওভারভিউ", Icons.Default.Dashboard, Routes.STUDENT_PORTAL),
    SNav("দৈনিক হাজিরা রেকর্ড", Icons.Default.CalendarMonth, Routes.STUDENT_ATTENDANCE),
    SNav("হিফজ ও কিতাবাত অগ্রগতি", Icons.Default.School, Routes.STUDENT_ACADEMIC),
    SNav("পরীক্ষা ও ফলাফল শিট", Icons.Default.EmojiEvents, Routes.STUDENT_EXAMS),
    SNav("ফি ও পেমেন্ট হিস্ট্রি", Icons.Default.CreditCard, Routes.FEES),
    SNav("সাপ্তাহিক ক্লাস রুটিন", Icons.Default.Schedule, Routes.STUDENT_ROUTINE),
    SNav("অ্যাসাইনমেন্ট ও বাড়ির পড়া", Icons.Default.Assignment, Routes.STUDENT_ASSIGNMENTS),
    SNav("ছুটির তালিকা", Icons.Default.EventBusy, Routes.STUDENT_HOLIDAYS),
    SNav("বার্তা", Icons.Default.Chat, Routes.MESSAGES),
    SNav("আবেদন ও মতামত", Icons.Default.Feedback, Routes.GUARDIAN_FEEDBACK),
    SNav("আইডি কার্ড ও সনদ", Icons.Default.Badge, Routes.GUARDIAN_DOCUMENTS),
    SNav("মাদরাসা নোটিশ বোর্ড", Icons.Default.Notifications, Routes.NOTIFICATIONS),
)

private val studentBottom = listOf(
    SNav("হোম", Icons.Default.Dashboard, Routes.STUDENT_PORTAL),
    SNav("হাজিরা", Icons.Default.CalendarMonth, Routes.STUDENT_ATTENDANCE),
    SNav("হিফজ", Icons.Default.School, Routes.STUDENT_ACADEMIC),
    SNav("ফলাফল", Icons.Default.EmojiEvents, Routes.STUDENT_EXAMS),
    SNav("ফি", Icons.Default.CreditCard, Routes.FEES)
)

private data class QuickItem(val title: String, val sub: String, val icon: ImageVector, val bg: Color, val fg: Color, val route: String?)

private val quickItems = listOf(
    QuickItem("দৈনিক হাজিরা", "মাসিক উপস্থিতি", Icons.Default.CalendarMonth, Color(0xFFF1F5F9), Color(0xFF334155), Routes.STUDENT_ATTENDANCE),
    QuickItem("হিফজ ও পাঠ", "সবক ও আমুখতা", Icons.Default.School, Color(0xFFF1F5F9), Color(0xFF334155), Routes.STUDENT_ACADEMIC),
    QuickItem("পরীক্ষার ফলাফল", "মার্কশিট ও মেধাস্থান", Icons.Default.EmojiEvents, Color(0xFFF1F5F9), Color(0xFF334155), Routes.STUDENT_EXAMS),
    QuickItem("ফি ও রসিদ", "পেমেন্ট হিস্ট্রি", Icons.Default.CreditCard, Color(0xFFF1F5F9), Color(0xFF334155), Routes.FEES),
    QuickItem("ক্লাস রুটিন", "সাপ্তাহিক সময়সূচি", Icons.Default.Schedule, Color(0xFFF1F5F9), Color(0xFF334155), Routes.STUDENT_ROUTINE),
    QuickItem("অ্যাসাইনমেন্ট", "বাড়ির পড়া", Icons.Default.Assignment, Color(0xFFF1F5F9), Color(0xFF334155), Routes.STUDENT_ASSIGNMENTS),
    QuickItem("ছুটির তালিকা", "ছুটি ও খোলার তারিখ", Icons.Default.EventBusy, Color(0xFFF1F5F9), Color(0xFF334155), Routes.STUDENT_HOLIDAYS),
    QuickItem("বার্তা", "শিক্ষক ও অফিসে বার্তা", Icons.Default.Chat, Color(0xFFF1F5F9), Color(0xFF334155), Routes.MESSAGES),
    QuickItem("আবেদন ও মতামত", "অভিভাবক আবেদন", Icons.Default.Feedback, Color(0xFFF1F5F9), Color(0xFF334155), Routes.GUARDIAN_FEEDBACK),
    QuickItem("আইডি কার্ড ও সনদ", "কার্ড ও সনদ দেখুন", Icons.Default.Badge, Color(0xFFF1F5F9), Color(0xFF334155), Routes.GUARDIAN_DOCUMENTS),
)

private fun bn(s: String): String = s.map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalScreen(
    onNavigate: (String) -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.studentState.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsState()
    val messagingUnread by viewModel.messagingUnread.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val portal = state.data
    val student = portal?.active_student

    LaunchedEffect(Unit) { viewModel.loadStudentPortal() }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = WebColors.Slate950, drawerShape = RoundedCornerShape(0.dp)) {
                Row(Modifier.fillMaxWidth().background(WebColors.Slate900).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(WebColors.Emerald600), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.School, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("কওমি ইআরপি", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("অভিভাবক ও শিক্ষার্থী পোর্টাল", color = WebColors.Emerald400, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Column(Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    studentDrawer.forEachIndexed { i, item ->
                        val active = i == 0
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (active) WebColors.Emerald600 else Color.Transparent)
                                .clickable(enabled = item.route != null) {
                                    scope.launch { drawerState.close() }
                                    item.route?.takeIf { it != Routes.STUDENT_PORTAL }?.let(onNavigate)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(item.icon, null, Modifier.size(18.dp), tint = if (active) Color.White else WebColors.Slate400)
                            Spacer(Modifier.width(12.dp))
                            Text(item.label, Modifier.weight(1f), color = if (active) Color.White else WebColors.Slate400, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            }
        }
    ) {
        Scaffold(
            containerColor = WebColors.Slate50,
            topBar = {
                Surface(color = Color.White, shadowElevation = 1.dp) {
                    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, null, tint = WebColors.Slate800) }
                        Column(Modifier.weight(1f)) {
                            Text("অভিভাবক ও শিক্ষার্থী পোর্টাল", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate800)
                            Text(student?.full_name ?: "", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WebColors.Emerald700, maxLines = 1)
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
                        IconButton(onClick = { onNavigate(Routes.SETTINGS) }) { Icon(Icons.Default.Settings, null, tint = WebColors.Slate500) }
                    }
                }
            },
            bottomBar = {
                Surface(color = Color.White.copy(alpha = 0.95f), shadowElevation = 8.dp) {
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp)) {
                        studentBottom.forEachIndexed { i, item ->
                            val active = i == 0
                            val tint = if (active) WebColors.Emerald700 else WebColors.Slate500
                            Column(
                                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = item.route != null && !active) { onNavigate(item.route!!) },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                            ) {
                                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (active) WebColors.Emerald50 else Color.Transparent).padding(4.dp)) {
                                    Icon(item.icon, null, tint = tint, modifier = Modifier.size(20.dp))
                                }
                                Text(item.label, fontSize = 10.sp, color = tint, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.isOfflineCache) {
                    item {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFBEB)).padding(10.dp)) {
                            Text("অফলাইন ক্যাশ থেকে তথ্য দেখানো হচ্ছে", color = Color(0xFF78350F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }
                state.error?.let { err ->
                    item {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1F2)).padding(10.dp)) {
                            Text(err, color = Color(0xFF9F1239), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (portal != null) {
                    if (portal.students.size > 1) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("সন্তান নির্বাচন করুন (${bn(portal.students.size.toString())} জন নিবন্ধিত)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate800)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(portal.students) { child ->
                                        val sel = child.id == student?.id
                                        Box(
                                            Modifier.clip(RoundedCornerShape(12.dp))
                                                .background(if (sel) WebColors.Emerald600 else Color.White)
                                                .clickable { viewModel.loadStudentPortal(child.id) }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(child.full_name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else WebColors.Slate800)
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
                                    .background(Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0F766E))))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                    Text(st.full_name.take(1), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text("নিয়মিত শিক্ষার্থী", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042F2E),
                                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF2DD4BF)).padding(horizontal = 8.dp, vertical = 2.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text(st.full_name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                                    Text(
                                        "রোল: ${bn(st.roll_number ?: "-")} • জামাত: ${st.classes?.name ?: "-"}",
                                        color = Color(0xFFCCFBF1), fontSize = 12.sp
                                    )
                                    Text("আইডি: ${bn(st.student_id_code ?: "-")}", color = Color(0xFFCCFBF1).copy(alpha = 0.8f), fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // KPI cards
                    val present = portal.attendance.count { it.status.equals("present", true) }
                    val absent = portal.attendance.count { it.status.equals("absent", true) }
                    val total = portal.attendance.size
                    val pct = if (total > 0) present * 100 / total else 0
                    val paid = portal.total_paid
                    val due = portal.total_due
                    val latestHifz = portal.hifz_logs.firstOrNull()
                    val latestExam = portal.exam_results.firstOrNull()

                    item {
                        StudentCard("উপস্থিতির হার", Icons.Default.CalendarMonth, Color(0xFFECFDF5), Color(0xFF047857)) {
                            Text("${bn(pct.toString())}%", fontSize = 26.sp, fontWeight = FontWeight.Black, color = WebColors.Slate900)
                            Text("উপস্থিত: ${bn(present.toString())} দিন  •  অনুপস্থিত: ${bn(absent.toString())} দিন", fontSize = 11.sp, color = WebColors.Slate500)
                        }
                    }
                    item {
                        StudentCard("চলমান সবক ও পাঠ", Icons.Default.School, Color(0xFFF0FDFA), Color(0xFF0F766E)) {
                            Text(latestHifz?.sabak?.let { "সবক: $it" } ?: "সবক নথিভুক্ত নেই", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate900)
                            latestHifz?.let { Text("সবকী: ${it.sabqi ?: "-"} | মনজিল: ${it.manzil ?: "-"}", fontSize = 11.sp, color = WebColors.Slate500) }
                        }
                    }
                    item {
                        StudentCard("পরিশোধিত ফি", Icons.Default.CreditCard, Color(0xFFEEF2FF), Color(0xFF4338CA)) {
                            Text("৳ ${bn(paid.toLong().toString())}", fontSize = 22.sp, fontWeight = FontWeight.Black, color = WebColors.Slate900)
                            Text(
                                if (portal.fee_invoices.isEmpty()) "ফি নির্ধারণ হয়নি / ইনভয়েস তৈরি হয়নি"
                                else if (due > 0) "বর্তমান বকেয়া: ৳ ${bn(due.toLong().toString())}"
                                else "কোনো বকেয়া নেই (পরিশোধিত)",
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                color = if (due > 0) Color(0xFFBE123C) else WebColors.Emerald700
                            )
                        }
                    }
                    item {
                        StudentCard("সর্বশেষ পরীক্ষার ফলাফল", Icons.Default.EmojiEvents, Color(0xFFFAF5FF), Color(0xFF7E22CE)) {
                            if (latestExam != null) {
                                Text(latestExam.exam_name ?: "পরীক্ষা", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate900)
                                Text("${latestExam.subject_name ?: ""} — ${latestExam.marks_obtained?.toInt() ?: "-"}/${latestExam.total_marks?.toInt() ?: "-"} ${latestExam.grade ?: ""}", fontSize = 11.sp, color = WebColors.Slate500)
                            } else {
                                Text("প্রকাশের অপেক্ষায়", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate900)
                                Text("কোনো প্রকাশিত পরীক্ষার ফলাফল এখনো যুক্ত হয়নি", fontSize = 11.sp, color = WebColors.Slate500)
                            }
                        }
                    }

                    // Quick menu
                    item {
                        Text("পোর্টাল দ্রুত মেনু", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate800)
                    }
                    items(quickItems.chunked(2)) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { q ->
                                Surface(
                                    Modifier.weight(1f).clickable(enabled = q.route != null) { onNavigate(q.route!!) },
                                    shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(q.bg).padding(8.dp)) {
                                            Icon(q.icon, null, tint = q.fg, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(q.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate800)
                                        Text(q.sub, fontSize = 10.sp, color = WebColors.Slate400)
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    if (portal.notices.isNotEmpty()) {
                        item { Text("মাদরাসা নোটিশ বোর্ড", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate800) }
                        items(portal.notices.take(5)) { n ->
                            Surface(shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900)
                                    n.content?.let { Text(it, fontSize = 12.sp, color = WebColors.Slate500, maxLines = 3) }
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
    title: String, icon: ImageVector, bg: Color, fg: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(bg).padding(8.dp)) {
                    Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500)
            }
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}
