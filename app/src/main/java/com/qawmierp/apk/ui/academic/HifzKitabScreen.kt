package com.qawmierp.apk.ui.academic

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.CreateKitabLogRequest
import com.qawmierp.apk.ui.components.ListSkeleton
import com.qawmierp.apk.ui.components.hifzManzilText
import com.qawmierp.apk.ui.components.hifzSabakText
import com.qawmierp.apk.ui.components.hifzSabqiText
import com.qawmierp.apk.ui.components.QawmiTopBar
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
            query.isBlank() || it.displayName.contains(query, true) || (it.roll_number ?: "").contains(query, true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                QawmiTopBar(
                    title = if (tab == 0) stringResource(R.string.misc_hifz_sabak_amukhta)
                    else stringResource(R.string.misc_kitabat_dars_diary),
                    subtitle = today,
                    onBack = onBack
                )
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                stringResource(R.string.misc_hifz_sabak),
                                stringResource(R.string.misc_kitabat)
                            ).forEachIndexed { i, label ->
                                val sel = tab == i
                                Box(
                                    Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                                        .background(
                                            if (sel) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { tab = i }
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                                    page_from = com.qawmierp.apk.core.i18n.parseFlexibleInt(pageFrom[it.id]),
                                    page_to = com.qawmierp.apk.core.i18n.parseFlexibleInt(pageTo[it.id]),
                                    remarks = remarks[it.id]?.takeIf { v -> v.isNotBlank() }
                                )
                            })
                        }
                    },
                    enabled = !state.isLoading && state.students.isNotEmpty(),
                    shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Save, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.isLoading) stringResource(R.string.misc_saving) else if (tab == 0) stringResource(R.string.misc_save_daily_entry) else stringResource(R.string.misc_save_kitab_lesson),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.statusMessage?.let { msg ->
                item {
                    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.primaryContainer).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            val pendingTotal = state.pendingHifzCount + state.pendingKitabCount
            if (pendingTotal > 0) {
                item {
                    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.secondaryContainer).padding(16.dp)) {
                        Text(
                            stringResource(R.string.misc_offline_pending_entries, state.pendingHifzCount, state.pendingKitabCount),
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
            state.syncError?.let { err ->
                item {
                    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.errorContainer).padding(16.dp)) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
            state.error?.let { err ->
                item {
                    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.errorContainer).padding(16.dp)) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
            if (state.isLoading && state.students.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item {
                    LinearProgressIndicator(
                        Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            if (state.classes.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedClassId == null,
                                onClick = { viewModel.selectClass(null) },
                                label = { Text(stringResource(R.string.misc_all_jamaats)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(state.classes, key = { it.id }) { cls ->
                            FilterChip(
                                selected = state.selectedClassId == cls.id,
                                onClick = { viewModel.selectClass(cls.id) },
                                label = { Text(cls.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (tab == 1) {
                item {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.tertiaryContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.misc_bulk_jamaat_lesson), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            OutlinedTextField(
                                value = bulkKitab, onValueChange = { bulkKitab = it },
                                placeholder = { Text(stringResource(R.string.misc_kitab_name_example), style = MaterialTheme.typography.bodyMedium) },
                                singleLine = true, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.misc_search_student_name_roll), style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(20.dp)) },
                    singleLine = true, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()
                )
            }

            if (students.isEmpty() && !state.isLoading) {
                item { Text(stringResource(R.string.misc_no_student_found), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(24.dp)) }
            }

            items(students, key = { it.id }) { s ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(s.displayClassName ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(stringResource(R.string.misc_roll_colon, s.roll_number ?: "-"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                label = { Text(stringResource(R.string.misc_kitab_name), style = MaterialTheme.typography.labelMedium) }, singleLine = true,
                                shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()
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
                Text(stringResource(R.string.misc_recent_records_count, count), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            if (tab == 0) {
                items(state.hifzLogs.take(20)) { h ->
                    LogCard(stringResource(R.string.misc_date_sabak, h.displayDate, hifzSabakText(h)), stringResource(R.string.misc_sabqi_manzil, hifzSabqiText(h), hifzManzilText(h)))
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
        label = { Text(label, style = MaterialTheme.typography.labelMedium) }, singleLine = true,
        shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LogCard(title: String, sub: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
