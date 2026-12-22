package com.qawmierp.apk.ui.academic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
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
import com.qawmierp.apk.core.network.dto.CreateKitabLogRequest
import com.qawmierp.apk.ui.portal.WebColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HifzKitabScreen(
    onBack: () -> Unit,
    viewModel: AcademicViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    // Per-student draft inputs
    val sabak = remember { mutableStateMapOf<String, String>() }
    val sabqi = remember { mutableStateMapOf<String, String>() }
    val manzil = remember { mutableStateMapOf<String, String>() }
    val kitab = remember { mutableStateMapOf<String, String>() }
    val pageFrom = remember { mutableStateMapOf<String, String>() }
    val pageTo = remember { mutableStateMapOf<String, String>() }
    val remarks = remember { mutableStateMapOf<String, String>() }
    var bulkKitab by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.loadStudents()
        viewModel.loadHifzAndKitab()
        viewModel.refreshPendingCounts()
    }

    val students = state.students.filter {
        query.isBlank() || it.full_name.contains(query, true) || (it.roll_number ?: "").contains(query, true)
    }

    Scaffold(
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Column(Modifier.statusBarsPadding()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800) }
                        Column(Modifier.weight(1f)) {
                            Text(if (tab == 0) "হিফজ সবক ও আমুখতা" else "কিতাবাত ও দরস পাঠ ডায়েরি", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
                            Text(today, fontSize = 11.sp, color = WebColors.Slate500)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("হিফজ সবক", "কিতাবাত").forEachIndexed { i, label ->
                            val sel = tab == i
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) WebColors.Emerald600 else WebColors.Slate100)
                                    .clickable { tab = i }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else Color(0xFF475569))
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Button(
                    onClick = {
                        if (tab == 0) {
                            viewModel.submitHifzEntries(today, state.students.filter { !sabak[it.id].isNullOrBlank() }.map {
                                HifzEntryDraft(
                                    studentId = it.id,
                                    classId = it.class_id ?: it.classes?.id,
                                    sabak = sabak[it.id]!!.trim(),
                                    sabqi = sabqi[it.id]?.takeIf { v -> v.isNotBlank() },
                                    manzil = manzil[it.id]?.takeIf { v -> v.isNotBlank() }
                                )
                            })
                        } else {
                            viewModel.submitKitabEntries(state.students.filter { !(kitab[it.id] ?: bulkKitab).isBlank() }.map {
                                CreateKitabLogRequest(
                                    student_id = it.id, log_date = today, kitab_name = (kitab[it.id] ?: bulkKitab).trim(),
                                    page_from = pageFrom[it.id]?.toIntOrNull(),
                                    page_to = pageTo[it.id]?.toIntOrNull(),
                                    remarks = remarks[it.id]?.takeIf { v -> v.isNotBlank() }
                                )
                            })
                        }
                    },
                    enabled = !state.isLoading && state.students.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WebColors.Emerald600),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Save, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (state.isLoading) "সংরক্ষণ হচ্ছে..." else if (tab == 0) "দৈনিক এন্ট্রি সংরক্ষণ করুন" else "কিতাব পাঠ সংরক্ষণ করুন",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.statusMessage?.let { msg ->
                item {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFECFDF5)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = WebColors.Emerald700, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(msg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF065F46))
                    }
                }
            }
            val pendingTotal = state.pendingHifzCount + state.pendingKitabCount
            if (pendingTotal > 0) {
                item {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFBEB)).padding(12.dp)) {
                        Text(
                            "অফলাইনে জমা এন্ট্রি: হিফজ ${state.pendingHifzCount} টি, কিতাব ${state.pendingKitabCount} টি — ইন্টারনেট পেলে সিঙ্ক হবে।",
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF78350F)
                        )
                    }
                }
            }
            state.syncError?.let { err ->
                item {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1F2)).padding(12.dp)) {
                        Text(err, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF9F1239))
                    }
                }
            }
            state.error?.let { err ->
                item {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1F2)).padding(12.dp)) {
                        Text(err, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF9F1239))
                    }
                }
            }
            if (state.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }

            if (state.classes.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedClassId == null,
                                onClick = { viewModel.selectClass(null) },
                                label = { Text("সব জামাত") }
                            )
                        }
                        items(state.classes, key = { it.id }) { cls ->
                            FilterChip(
                                selected = state.selectedClassId == cls.id,
                                onClick = { viewModel.selectClass(cls.id) },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                }
            }

            if (tab == 1) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFEEF2FF), border = BorderStroke(1.dp, Color(0xFFC7D2FE))) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("একত্রে পুরো জামাতের পাঠ নির্ধারণ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF312E81))
                            OutlinedTextField(
                                value = bulkKitab, onValueChange = { bulkKitab = it },
                                placeholder = { Text("কিতাবের নাম (যেমন: হেদায়া)", fontSize = 12.sp) },
                                singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("শিক্ষার্থীর নাম বা রোল লিখে খুঁজুন...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(18.dp)) },
                    singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                )
            }

            if (students.isEmpty() && !state.isLoading) {
                item { Text("কোন শিক্ষার্থী পাওয়া যায়নি।", color = WebColors.Slate400, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(24.dp)) }
            }

            items(students, key = { it.id }) { s ->
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.full_name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
                                Text(s.classes?.name ?: "", fontSize = 11.sp, color = WebColors.Slate500)
                            }
                            Text("রোল: ${s.roll_number ?: "-"}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500)
                        }
                        if (tab == 0) {
                            Field("সবক", sabak, s.id)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.weight(1f)) { Field("সবকী", sabqi, s.id) }
                                Box(Modifier.weight(1f)) { Field("মনজিল", manzil, s.id) }
                            }
                        } else {
                            OutlinedTextField(
                                value = kitab[s.id] ?: bulkKitab, onValueChange = { kitab[s.id] = it },
                                label = { Text("কিতাবের নাম", fontSize = 11.sp) }, singleLine = true,
                                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.weight(1f)) { Field("পৃষ্ঠা থেকে", pageFrom, s.id) }
                                Box(Modifier.weight(1f)) { Field("পৃষ্ঠা পর্যন্ত", pageTo, s.id) }
                            }
                            Field("মন্তব্য", remarks, s.id)
                        }
                    }
                }
            }

            // Recent logs
            val count = if (tab == 0) state.hifzLogs.size else state.kitabLogs.size
            item {
                Text("সাম্প্রতিক রেকর্ড ($count)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate800)
            }
            if (tab == 0) {
                items(state.hifzLogs.take(20)) { h ->
                    LogCard("${h.displayDate} — সবক: ${h.sabak ?: h.sabak_page?.let { "পৃষ্ঠা $it" } ?: "-"}", "সবকী: ${h.sabqi ?: h.saboki_para?.let { "পারা $it" } ?: "-"} | মনজিল: ${h.manzil ?: h.amukhta_para?.let { "পারা $it" } ?: "-"}")
                }
            } else {
                items(state.kitabLogs.take(20)) { k ->
                    LogCard("${k.displayDate} — ${k.kitab_name ?: "কিতাব"}", "পৃষ্ঠা: ${k.page_from ?: "-"} থেকে ${k.page_to ?: "-"}")
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, map: MutableMap<String, String>, id: String) {
    OutlinedTextField(
        value = map[id] ?: "", onValueChange = { map[id] = it },
        label = { Text(label, fontSize = 11.sp) }, singleLine = true,
        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LogCard(title: String, sub: String) {
    Surface(shape = RoundedCornerShape(12.dp), color = WebColors.Slate50, border = BorderStroke(1.dp, WebColors.Slate200)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900)
            Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
        }
    }
}
