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
import com.qawmierp.apk.core.network.dto.BulkAttendanceRecordDto
import com.qawmierp.apk.ui.portal.WebColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class StatusOpt(val key: String, val label: String, val active: Color)

// Same keys/labels/colours as the web AttendanceForm (server expects capitalised keys).
private val statusOptions = listOf(
    StatusOpt("Present", "উপস্থিত", Color(0xFF059669)),
    StatusOpt("Absent", "অনুপস্থিত", Color(0xFFDC2626)),
    StatusOpt("Late", "বিলম্ব", Color(0xFFD97706)),
    StatusOpt("Leave", "ছুটি", Color(0xFF2563EB))
)

private fun bn(n: Int): String =
    n.toString().map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    onBack: () -> Unit,
    viewModel: AcademicViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val statusMap = remember { mutableStateMapOf<String, String>() }
    val notesMap = remember { mutableStateMapOf<String, String>() }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadStudents() }

    val students = state.students.filter {
        query.isBlank() || it.full_name.contains(query, true) || (it.roll_number ?: "").contains(query, true)
    }
    val all = state.students
    fun count(k: String) = all.count { statusMap[it.id] == k }
    val unmarked = all.count { statusMap[it.id] == null }

    Scaffold(
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800) }
                    Column(Modifier.weight(1f)) {
                        Text("দৈনিক হাজিরা গ্রহণ", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
                        Text(today, fontSize = 11.sp, color = WebColors.Slate500)
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Button(
                    onClick = {
                        val records = all.mapNotNull { s ->
                            statusMap[s.id]?.let {
                                BulkAttendanceRecordDto(s.id, it, notesMap[s.id]?.takeIf { n -> n.isNotBlank() })
                            }
                        }
                        viewModel.submitBulkAttendance(today, records)
                    },
                    enabled = all.size > unmarked && !state.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WebColors.Emerald600),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Save, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isLoading) "সংরক্ষণ হচ্ছে..." else "হাজিরা সংরক্ষণ করুন", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFECFDF5))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = WebColors.Emerald700, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(msg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF065F46))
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

            // Summary counters
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        statusOptions.forEach { Counter(it.label, count(it.key), it.active) }
                        Counter("বাকি", unmarked, WebColors.Slate500)
                    }
                }
            }

            // Bulk actions
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Present" to "সবাই উপস্থিত", "Absent" to "সবাই অনুপস্থিত", "Leave" to "সবাই ছুটি").forEach { (k, label) ->
                        OutlinedButton(
                            onClick = { all.forEach { statusMap[it.id] = k } },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate800, maxLines = 1) }
                    }
                }
            }

            // Search
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("শিক্ষার্থীর নাম বা রোল নম্বর দিয়ে খুঁজুন...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (students.isEmpty() && !state.isLoading) {
                item {
                    Text("কোন শিক্ষার্থী পাওয়া যায়নি।", color = WebColors.Slate400, fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().padding(24.dp))
                }
            }

            items(students, key = { it.id }) { s ->
                val current = statusMap[s.id]
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, WebColors.Slate200)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.full_name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
                                Text(s.classes?.name ?: "", fontSize = 11.sp, color = WebColors.Slate500)
                            }
                            Text("রোল: ${s.roll_number ?: "-"}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WebColors.Slate500)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            statusOptions.forEach { st ->
                                val sel = current == st.key
                                Box(
                                    Modifier.weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) st.active else WebColors.Slate100)
                                        .clickable { statusMap[s.id] = st.key }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        st.label, fontSize = 12.sp,
                                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = if (sel) Color.White else Color(0xFF475569), maxLines = 1
                                    )
                                }
                            }
                        }
                        if (current != null && current != "Present") {
                            OutlinedTextField(
                                value = notesMap[s.id] ?: "",
                                onValueChange = { notesMap[s.id] = it },
                                placeholder = { Text("মন্তব্য বা কারণ লিখুন...", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Counter(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(bn(value), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = WebColors.Slate500)
    }
}
