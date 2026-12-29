package com.qawmierp.apk.ui.finance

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
fun FinanceScreen(
    onBack: () -> Unit,
    viewModel: FinanceViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val tabs = listOf(stringResource(R.string.misc_expense), stringResource(R.string.misc_zakat_and_funds), stringResource(R.string.misc_donors_and_donations), stringResource(R.string.misc_mahfil_and_collection))

    Scaffold(
        topBar = {
            QawmiTopBar(title = stringResource(R.string.misc_accounts_zakat_donations), onBack = onBack)
        },
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 2) {
                FloatingActionButton(onClick = { showAddDialog = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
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
                    0 -> items(state.expenses) { exp ->
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(16.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, fontWeight = FontWeight.Bold)
                                    Text("${exp.category ?: stringResource(R.string.misc_general)} • ${exp.expense_date ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(stringResource(R.string.misc_taka_amount, exp.amount.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    1 -> items(state.funds) { fund ->
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(16.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fund.name, fontWeight = FontWeight.Bold)
                                    Text(fund.fund_type ?: "General", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(stringResource(R.string.misc_taka_amount, fund.balance.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    2 -> {
                        item { Text(stringResource(R.string.misc_recent_donations_count, state.donations.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.donations) { don ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Row(modifier = Modifier.padding(16.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(don.donor_name ?: stringResource(R.string.misc_donor), fontWeight = FontWeight.Bold)
                                        Text("${don.donation_date ?: ""} • ${don.payment_method ?: "cash"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(stringResource(R.string.misc_taka_amount, don.amount.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_registered_donors_count, state.donors.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.donors) { donor ->
                            OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(donor.full_name, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.misc_mobile_value, donor.phone ?: "-"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    3 -> items(state.fundraising) { f ->
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(f.title, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.misc_collected_target, f.collected_amount.toInt(), f.target_amount.toInt()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LinearProgressIndicator(
                                    progress = {
                                        if (f.target_amount > 0) (f.collected_amount / f.target_amount).toFloat().coerceIn(0f, 1f) else 0f
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var titleOrDonor by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("2026-11-15") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (selectedTab == 0) stringResource(R.string.misc_new_expense_entry) else stringResource(R.string.misc_new_donation_entry)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleOrDonor,
                        onValueChange = { titleOrDonor = it },
                        label = { Text(if (selectedTab == 0) stringResource(R.string.misc_expense_details) else stringResource(R.string.misc_donor_name)) },
                        shape = MaterialTheme.shapes.small
                    )
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text(stringResource(R.string.misc_amount_taka)) }, shape = MaterialTheme.shapes.small)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(stringResource(R.string.misc_date_ymd)) }, shape = MaterialTheme.shapes.small)
                }
            },
            confirmButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (selectedTab == 0) viewModel.addExpense(titleOrDonor, amt, date)
                    else viewModel.addDonation(titleOrDonor, amt, date)
                    showAddDialog = false
                }) { Text(stringResource(R.string.misc_save)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = { showAddDialog = false }) { Text(stringResource(R.string.misc_cancel)) }
            }
        )
    }
}
