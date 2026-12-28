package com.qawmierp.apk.ui.academic

import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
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
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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

    val students = remember(state.students, query) {
        state.students.filter {
            query.isBlank() || it.full_name.contains(query, true) || (it.roll_number ?: "").contains(query, true)
        }
    }

    Scaffold(
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Column(Modifier.statusBarsPadding()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800) }
                        Column(Modifier.weight(1f)) {
                            Text(if (tab == 0) stringResource(R.string.misc_hifz_sabak_amukhta) else stringResource(R.string.misc_kitabat_dars_diary), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
                            Text(today, fontSize = 11.sp, color = WebColors.Slate500)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(stringResource(R.string.misc_hifz_sabak), stringResource(R.string.misc_kitabat)).forEachIndexed { i, label ->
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
            // Batch 27 A2: same surface as the outer NavigationBar below it
            // (divider on top only) so save bar + nav read as one surface.
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                        modifier = Modifier.fillMaxWidth().padding(12.dp).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Save, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.isLoading) stringResource(R.string.misc_saving) else if (tab == 0) stringResource(R.string.misc_save_daily_entry) else stringResource(R.string.misc_save_kitab_lesson),
                            fontWeight = FontWeight.Bold, fontSize = 13.sp
                        )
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
                            stringResource(R.string.misc_offline_pending_entries, state.pendingHifzCount, state.pendingKitabCount),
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
                                label = { Text(stringResource(R.string.misc_all_jamaats)) }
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
                            Text(stringResource(R.string.misc_bulk_jamaat_lesson), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF312E81))
                            OutlinedTextField(
                                value = bulkKitab, onValueChange = { bulkKitab = it },
                                placeholder = { Text(stringResource(R.string.misc_kitab_name_example), fontSize = 12.sp) },
                                singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.misc_search_student_name_roll), fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(18.dp)) },
                    singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                )
            }

            if (students.isEmpty() && !state.isLoading) {
                item { Text(stringResource(R.string.misc_no_student_found), color = WebColors.Slate400, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(24.dp)) }
            }

            items(students, key = { it.id }) { s ->
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.full_name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
                                Text(s.classes?.name ?: "", fontSize = 11.sp, color = WebColors.Slate500)
                            }
                            Text(stringResource(R.string.misc_roll_colon, s.roll_number ?: "-"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500)
                        }
                        if (tab == 0) {
                            Field(stringResource(R.string.misc_sabak), sabak, s.id)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.weight(1f)) { Field(stringResource(R.string.misc_sabqi), sabqi, s.id) }
                                Box(Modifier.weight(1f)) { Field(stringResource(R.string.misc_manzil), manzil, s.id) }
                            }
                        } else {
                            OutlinedTextField(
                                value = kitab[s.id] ?: bulkKitab, onValueChange = { kitab[s.id] = it },
                                label = { Text(stringResource(R.string.misc_kitab_name), fontSize = 11.sp) }, singleLine = true,
                                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.weight(1f)) { Field(stringResource(R.string.misc_page_from), pageFrom, s.id) }
                                Box(Modifier.weight(1f)) { Field(stringResource(R.string.misc_page_to), pageTo, s.id) }
                            }
                            Field(stringResource(R.string.misc_remarks), remarks, s.id)
                        }
                    }
                }
            }

            // Recent logs
            val count = if (tab == 0) state.hifzLogs.size else state.kitabLogs.size
            item {
                Text(stringResource(R.string.misc_recent_records_count, count), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate800)
            }
            if (tab == 0) {
                items(state.hifzLogs.take(20)) { h ->
                    LogCard(stringResource(R.string.misc_date_sabak, h.displayDate, h.sabak ?: h.sabak_page?.let { AppStrings.get(R.string.misc_page_value, it) } ?: "-"), stringResource(R.string.misc_sabqi_manzil, h.sabqi ?: h.saboki_para?.let { AppStrings.get(R.string.misc_para_value, it) } ?: "-", h.manzil ?: h.amukhta_para?.let { AppStrings.get(R.string.misc_para_value, it) } ?: "-"))
                }
            } else {
                items(state.kitabLogs.take(20)) { k ->
                    LogCard("${k.displayDate} — ${k.kitab_name ?: stringResource(R.string.misc_kitab)}", stringResource(R.string.misc_page_range, k.page_from ?: "-", k.page_to ?: "-"))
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
