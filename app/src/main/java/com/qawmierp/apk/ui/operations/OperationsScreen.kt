package com.qawmierp.apk.ui.operations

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
fun OperationsScreen(
    onBack: () -> Unit,
    viewModel: OperationsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNoticeDialog by remember { mutableStateOf(false) }

    val tabs = listOf(stringResource(R.string.misc_boarding), stringResource(R.string.misc_library), stringResource(R.string.misc_inventory_and_vehicles), stringResource(R.string.misc_notice_and_sms), stringResource(R.string.misc_tarbiyah_and_security))

    Scaffold(
        topBar = {
            QawmiTopBar(title = stringResource(R.string.misc_operations_and_security), onBack = onBack)
        },
        floatingActionButton = {
            if (selectedTab == 3) {
                FloatingActionButton(onClick = { showNoticeDialog = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Default.Add, contentDescription = "Publish Notice")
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
                    0 -> {
                        item { Text(stringResource(R.string.misc_meal_accounts_count, state.meals.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.meals) { meal ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Row(modifier = Modifier.padding(16.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${meal.date} • ${meal.meal_type ?: stringResource(R.string.misc_meal)}", fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.misc_student_count, meal.total_students), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(stringResource(R.string.misc_taka_amount, meal.cost.toInt()), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_bazar_expenses_count, state.bazar.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.bazar) { b ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Row(modifier = Modifier.padding(16.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(b.item_name, fontWeight = FontWeight.Bold)
                                        Text("${b.date} • ${b.quantity ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(stringResource(R.string.misc_taka_amount, b.total_price.toInt()), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    1 -> {
                        item { Text(stringResource(R.string.misc_library_count, state.books.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.books) { book ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(book.title, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.misc_author_available, book.author ?: "-", book.available_copies, book.total_copies), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_issued_books_count, state.bookIssues.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.bookIssues) { issue ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(issue.book_title ?: stringResource(R.string.misc_book), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.misc_student_status, issue.student_name ?: "-", issue.status), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    2 -> {
                        item { Text(stringResource(R.string.misc_inventory_count, state.inventory.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.inventory) { item ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Row(modifier = Modifier.padding(16.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.item_name, fontWeight = FontWeight.Bold)
                                        Text(item.category ?: stringResource(R.string.misc_general), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${item.quantity} ${item.unit ?: ""}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_transport_count, state.transport.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.transport) { t ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(t.vehicle_name, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.misc_route_driver, t.route_name ?: "-", t.driver_name ?: "-", t.driver_phone ?: "-"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    3 -> {
                        item { Text(stringResource(R.string.misc_notice_board_count, state.notices.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.notices) { n ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold)
                                    n.content?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_sms_log_count, state.smsLogs.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.smsLogs) { sms ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("${sms.recipient} • ${sms.status}", fontWeight = FontWeight.Bold)
                                    Text(sms.message, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    4 -> {
                        item { Text(stringResource(R.string.misc_tarbiyah_badges_count, state.badges.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.badges) { badge ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Row(modifier = Modifier.padding(16.dp)) {
                                    Text(badge.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                    Text("${badge.points} pts", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_biometric_devices_count, state.biometricDevices.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.biometricDevices) { dev ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Row(modifier = Modifier.padding(16.dp)) {
                                    Text(dev.device_name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                    Text(dev.status.uppercase(), color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_security_audit_log_count, state.auditLogs.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.auditLogs) { log ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("${log.action} (${log.entity ?: "-"})", fontWeight = FontWeight.Bold)
                                    Text("${log.actor_name ?: "System"} • ${log.created_at ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNoticeDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoticeDialog = false },
            title = { Text(stringResource(R.string.misc_publish_new_notice)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.misc_title)) }, shape = MaterialTheme.shapes.small)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text(stringResource(R.string.misc_details)) }, shape = MaterialTheme.shapes.small)
                }
            },
            confirmButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    viewModel.publishNotice(title, content)
                    showNoticeDialog = false
                }) { Text(stringResource(R.string.misc_publish)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = { showNoticeDialog = false }) { Text(stringResource(R.string.misc_cancel)) }
            }
        )
    }
}
