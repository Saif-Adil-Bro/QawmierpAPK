package com.qawmierp.apk.ui.portal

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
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
    val state by viewModel.studentState.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadStudentPortal() }

    Scaffold(
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800) }
                    Column(Modifier.weight(1f)) {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
                        Text(state.data?.active_student?.full_name ?: subtitle, fontSize = 11.sp, color = WebColors.Emerald700, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.isOfflineCache) item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFBEB)).padding(10.dp)) {
                    Text("অফলাইন ক্যাশ থেকে তথ্য দেখানো হচ্ছে", color = Color(0xFF78350F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }
            state.error?.let { e -> item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1F2)).padding(10.dp)) {
                    Text(e, color = Color(0xFF9F1239), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            } }
            state.data?.let { content(it) }
        }
    }
}

private typealias LazyColumnScopeBuilder = androidx.compose.foundation.lazy.LazyListScope.(StudentPortalDto) -> Unit

@Composable
private fun WhiteCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color) {
    Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp))
}

private fun EmptyItem(scope: androidx.compose.foundation.lazy.LazyListScope, msg: String) {
    scope.item {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(24.dp), contentAlignment = Alignment.Center) {
            Text(msg, fontSize = 12.sp, color = WebColors.Slate400)
        }
    }
}

// ---------------- Attendance ----------------
@Composable
fun StudentAttendanceScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    StudentPageFrame("দৈনিক হাজিরা রেকর্ড", "", onBack, viewModel) { p ->
        fun c(k: String) = p.attendance.count { it.status.equals(k, true) }
        val total = p.attendance.size
        val pct = if (total > 0) c("present") * 100 / total else 0
        item {
            WhiteCard {
                Text("উপস্থিতির হার", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500)
                Text("${bn(pct.toString())}%", fontSize = 28.sp, fontWeight = FontWeight.Black, color = WebColors.Slate900)
                LinearProgressIndicator(progress = { pct / 100f }, Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = WebColors.Emerald600, trackColor = WebColors.Slate100)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("উপস্থিত" to "Present", "অনুপস্থিত" to "Absent", "বিলম্ব" to "Late", "ছুটি" to "Leave").forEach { (l, k) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(bn(c(k).toString()), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = statusColor(k))
                            Text(l, fontSize = 10.sp, color = WebColors.Slate500, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (p.attendance.isEmpty()) EmptyItem(this, "কোনো হাজিরা রেকর্ড পাওয়া যায়নি।")
        items(p.attendance) { a ->
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(bn(a.date), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900)
                        a.remarks?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 11.sp, color = WebColors.Slate500) }
                    }
                    val key = a.status.replaceFirstChar { it.uppercase() }
                    Pill(statusLabel(key), statusColor(key).copy(alpha = 0.12f), statusColor(key))
                }
            }
        }
    }
}

private fun statusColor(k: String) = when (k) {
    "Present" -> Color(0xFF059669); "Absent" -> Color(0xFFDC2626); "Late" -> Color(0xFFD97706); else -> Color(0xFF2563EB)
}
private fun statusLabel(k: String) = when (k) {
    "Present" -> "উপস্থিত"; "Absent" -> "অনুপস্থিত"; "Late" -> "বিলম্ব"; "Leave" -> "ছুটি"; else -> k
}

// ---------------- Hifz & Kitabat ----------------
@Composable
fun StudentAcademicScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    StudentPageFrame("হিফজ ও কিতাবাত অগ্রগতি", "", onBack, viewModel) { p ->
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("হিফজ সবক (${bn(p.hifz_logs.size.toString())})", "কিতাবাত (${bn(p.kitab_logs.size.toString())})").forEachIndexed { i, l ->
                    val sel = tab == i
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(if (sel) WebColors.Emerald600 else WebColors.Slate100)
                            .clickable { tab = i }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(l, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else Color(0xFF475569)) }
                }
            }
        }
        if (tab == 0) {
            if (p.hifz_logs.isEmpty()) EmptyItem(this, "কোনো হিফজ রেকর্ড নেই।")
            items(p.hifz_logs) { h ->
                WhiteCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(bn(h.displayDate), Modifier.weight(1f), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500)
                        h.status?.let { Pill(it, Color(0xFFECFDF5), Color(0xFF047857)) }
                    }
                    Text("সবক: ${h.sabak ?: "-"}", fontWeight = FontWeight.Black, fontSize = 14.sp, color = WebColors.Slate900)
                    Text("সবকী: ${h.sabqi ?: "-"}  |  মনজিল: ${h.manzil ?: "-"}", fontSize = 11.sp, color = WebColors.Slate500)
                    h.remarks?.takeIf { it.isNotBlank() }?.let { Text("উস্তাদের মন্তব্য: $it", fontSize = 11.sp, color = WebColors.Slate800) }
                }
            }
        } else {
            if (p.kitab_logs.isEmpty()) EmptyItem(this, "কোনো কিতাবাত রেকর্ড নেই।")
            items(p.kitab_logs) { k ->
                WhiteCard {
                    Text(bn(k.displayDate), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500)
                    Text(k.kitab_name ?: "কিতাব", fontWeight = FontWeight.Black, fontSize = 14.sp, color = WebColors.Slate900)
                    Text("পৃষ্ঠা: ${bn((k.page_from ?: "-").toString())} থেকে ${bn((k.page_to ?: "-").toString())}", fontSize = 11.sp, color = WebColors.Slate500)
                    k.remarks?.takeIf { it.isNotBlank() }?.let { Text("মন্তব্য: $it", fontSize = 11.sp, color = WebColors.Slate800) }
                }
            }
        }
    }
}

// ---------------- Exams ----------------
@Composable
fun StudentExamsScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    StudentPageFrame("পরীক্ষা ও ফলাফল শিট", "", onBack, viewModel) { p ->
        if (p.exam_results.isEmpty()) EmptyItem(this, "কোনো প্রকাশিত পরীক্ষার ফলাফল এখনো যুক্ত হয়নি।")
        val grouped = p.exam_results.groupBy { it.exam_name ?: "পরীক্ষা" }
        grouped.forEach { (exam, rows) ->
            item {
                WhiteCard {
                    Text(exam, fontWeight = FontWeight.Black, fontSize = 14.sp, color = WebColors.Slate900)
                    val got = rows.sumOf { it.marks_obtained ?: 0.0 }
                    val max = rows.sumOf { it.total_marks ?: 0.0 }
                    Text("মোট: ${bn(got.toInt().toString())}/${bn(max.toInt().toString())}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7E22CE))
                    Spacer(Modifier.height(4.dp))
                    rows.forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(r.subject_name ?: "-", Modifier.weight(1f), fontSize = 13.sp, color = WebColors.Slate800)
                            Text("${bn((r.marks_obtained?.toInt() ?: "-").toString())}/${bn((r.total_marks?.toInt() ?: "-").toString())}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate900)
                            r.grade?.let { Spacer(Modifier.width(8.dp)); Pill(it, Color(0xFFFAF5FF), Color(0xFF7E22CE)) }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Assignments ----------------
@Composable
fun StudentAssignmentsScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    // StudentPageFrame reloads the portal with the selected child id.
    StudentPageFrame("অ্যাসাইনমেন্ট ও বাড়ির পড়া", "", onBack, viewModel) { p ->
        if (p.assignments.isEmpty()) EmptyItem(this, "কোনো অ্যাসাইনমেন্ট নেই।")
        items(p.assignments, key = { it.id }) { a ->
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        a.title.ifBlank { "অ্যাসাইনমেন্ট" },
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Black, fontSize = 14.sp, color = WebColors.Slate900
                    )
                    (a.type_bangla ?: a.type)?.let {
                        Pill(it, Color(0xFFECFDF5), Color(0xFF047857))
                    }
                }
                val meta = listOfNotNull(
                    a.subject_name,
                    a.teacher_name?.let { "উস্তাদ: $it" },
                    a.assigned_date?.let { "দেওয়া: ${bn(it)}" },
                    a.due_date?.let { "জমা: ${bn(it)}" }
                ).joinToString(" • ")
                if (meta.isNotBlank()) Text(meta, fontSize = 11.sp, color = WebColors.Slate500)
                a.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 12.sp, color = WebColors.Slate800)
                }
                val pages = listOfNotNull(a.page_from, a.page_to).joinToString(" - ")
                if (pages.isNotBlank()) {
                    Text("পৃষ্ঠা: ${bn(pages)}", fontSize = 11.sp, color = WebColors.Slate500)
                }
            }
        }
    }
}

// ---------------- Holidays ----------------
private fun holidayCategoryBn(category: String?): String = when (category) {
    "exam_vacation" -> "পরীক্ষার ছুটি"
    "eid_vacation" -> "ঈদের ছুটি"
    "ramadan" -> "রমজানের অবকাশ"
    "religious" -> "ধর্মীয় ও বিশেষ ছুটি"
    "national" -> "জাতীয় দিবস"
    "emergency" -> "জরুরি / দুর্যোগকালীন বন্ধ"
    "general" -> "সাধারণ ছুটি"
    else -> category ?: "ছুটি"
}

@Composable
fun StudentHolidaysScreen(onBack: () -> Unit, viewModel: PortalViewModel = hiltViewModel()) {
    StudentPageFrame("ছুটির তালিকা", "", onBack, viewModel) { p ->
        if (p.holidays.isEmpty()) EmptyItem(this, "কোনো ছুটির ঘোষণা নেই।")
        items(p.holidays, key = { it.id }) { h ->
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        h.title.ifBlank { "ছুটি" },
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Black, fontSize = 14.sp, color = WebColors.Slate900
                    )
                    Pill(holidayCategoryBn(h.category), Color(0xFFEEF2FF), Color(0xFF4338CA))
                }
                Text(
                    "${bn(h.start_date ?: "-")} থেকে ${bn(h.end_date ?: "-")}" +
                        (h.total_days?.let { " • ${bn(it.toString())} দিন" } ?: ""),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500
                )
                h.reopen_date?.let {
                    Text(
                        "মাদরাসা খুলবে: ${bn(it)}" + (h.reopen_time?.let { t -> " • $t" } ?: ""),
                        fontSize = 11.sp, color = WebColors.Emerald700
                    )
                }
                h.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 12.sp, color = WebColors.Slate800)
                }
            }
        }
    }
}
