package com.qawmierp.apk.ui.finance

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R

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
            TopAppBar(
                title = { Text(stringResource(R.string.misc_accounts_zakat_donations)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 2) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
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

            if (state.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.error?.let { err ->
                OutlinedCard(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(err, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = { viewModel.loadAll() }) { Text(stringResource(R.string.misc_try_again)) }
                    }
                }
            }

            state.statusMessage?.let { msg ->
                Card(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(msg, modifier = Modifier.padding(12.dp))
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    0 -> items(state.expenses) { exp ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, fontWeight = FontWeight.Bold)
                                    Text("${exp.category ?: stringResource(R.string.misc_general)} • ${exp.expense_date ?: ""}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(stringResource(R.string.misc_taka_amount, exp.amount.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    1 -> items(state.funds) { fund ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fund.name, fontWeight = FontWeight.Bold)
                                    Text(fund.fund_type ?: "General", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(stringResource(R.string.misc_taka_amount, fund.balance.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    2 -> {
                        item { Text(stringResource(R.string.misc_recent_donations_count, state.donations.size), fontWeight = FontWeight.Bold) }
                        items(state.donations) { don ->
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(don.donor_name ?: stringResource(R.string.misc_donor), fontWeight = FontWeight.Bold)
                                        Text("${don.donation_date ?: ""} • ${don.payment_method ?: "cash"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(stringResource(R.string.misc_taka_amount, don.amount.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.misc_registered_donors_count, state.donors.size), fontWeight = FontWeight.Bold) }
                        items(state.donors) { donor ->
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(donor.full_name, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.misc_mobile_value, donor.phone ?: "-"), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    3 -> items(state.fundraising) { f ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(f.title, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.misc_collected_target, f.collected_amount.toInt(), f.target_amount.toInt()), style = MaterialTheme.typography.bodySmall)
                                LinearProgressIndicator(
                                    progress = {
                                        if (f.target_amount > 0) (f.collected_amount / f.target_amount).toFloat().coerceIn(0f, 1f) else 0f
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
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
                        label = { Text(if (selectedTab == 0) stringResource(R.string.misc_expense_details) else stringResource(R.string.misc_donor_name)) }
                    )
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text(stringResource(R.string.misc_amount_taka)) })
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(stringResource(R.string.misc_date_ymd)) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (selectedTab == 0) viewModel.addExpense(titleOrDonor, amt, date)
                    else viewModel.addDonation(titleOrDonor, amt, date)
                    showAddDialog = false
                }) { Text(stringResource(R.string.misc_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.misc_cancel)) }
            }
        )
    }
}
