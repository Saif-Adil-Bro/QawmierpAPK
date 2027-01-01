package com.qawmierp.apk.ui.exams

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.ui.components.QawmiTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamsScreen(
    onBack: () -> Unit,
    viewModel: ExamsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val tabs = listOf(stringResource(R.string.misc_exam), stringResource(R.string.misc_results), stringResource(R.string.misc_routine), stringResource(R.string.misc_leave_and_admission))

    Scaffold(
        topBar = {
            QawmiTopBar(title = stringResource(R.string.misc_exams_leave_admission), onBack = onBack)
        },
        floatingActionButton = {
            if (selectedTab == 3) {
                FloatingActionButton(onClick = { showLeaveDialog = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Default.Add, contentDescription = "Apply Leave")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
                }
            }

            if (state.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.primaryContainer)
            state.error?.let { err ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { viewModel.loadAll() }, shape = MaterialTheme.shapes.small, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.misc_try_again)) }
                    }
                }
            }

            state.statusMessage?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text(msg, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    0 -> items(state.exams) { exam ->
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(exam.displayName, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.misc_date_range_status, exam.start_date ?: "-", exam.end_date ?: "-", exam.status ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    1 -> items(state.results) { res ->
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(16.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.displayStudentName, fontWeight = FontWeight.Bold)
                                    Text(res.subject_name ?: stringResource(R.string.misc_subject), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${res.marks_obtained}/${res.total_marks} (${res.grade ?: "-"})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    2 -> items(state.routines) { r ->
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("${r.class_name ?: "-"} • ${r.subject_name ?: "-"}", fontWeight = FontWeight.Bold)
                                Text("${r.exam_date ?: ""} (${r.start_time ?: ""} - ${r.end_time ?: ""})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    3 -> {
                        item { Text(stringResource(R.string.misc_leave_applications_count, state.leaves.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.leaves) { leave ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(leave.applicant_name ?: stringResource(R.string.misc_applicant), fontWeight = FontWeight.Bold)
                                    Text("${leave.reason ?: ""} (${leave.start_date ?: ""} - ${leave.end_date ?: ""}) • ${leave.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_new_admission_applications_count, state.admissions.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.admissions) { adm ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(adm.applicant_name, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.misc_class_status, adm.applied_class ?: "-", adm.status), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLeaveDialog) {
        var reason by remember { mutableStateOf("") }
        var startDate by remember { mutableStateOf("2026-11-15") }
        var endDate by remember { mutableStateOf("2026-11-16") }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(stringResource(R.string.misc_leave_application)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(stringResource(R.string.misc_reason)) }, shape = MaterialTheme.shapes.small)
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text(stringResource(R.string.misc_start_date_ymd)) }, shape = MaterialTheme.shapes.small)
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text(stringResource(R.string.misc_end_date_ymd)) }, shape = MaterialTheme.shapes.small)
                }
            },
            confirmButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    viewModel.applyLeave(reason, startDate, endDate)
                    showLeaveDialog = false
                }) { Text(stringResource(R.string.misc_submit)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = { showLeaveDialog = false }) { Text(stringResource(R.string.misc_cancel)) }
            }
        )
    }
}
