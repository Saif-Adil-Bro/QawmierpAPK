package com.qawmierp.apk.ui.gate

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.GatePassDto
import com.qawmierp.apk.ui.p2.P2Card
import com.qawmierp.apk.ui.p2.P2Dropdown
import com.qawmierp.apk.ui.p2.P2Frame
import com.qawmierp.apk.ui.p2.P2Pill
import com.qawmierp.apk.ui.p2.P2SaveButton
import com.qawmierp.apk.ui.p2.P2SectionTitle
import com.qawmierp.apk.ui.p2.P2TextField
import com.qawmierp.apk.ui.p2.bnDigits
import com.qawmierp.apk.ui.p2.p2Empty

/**
 * Batch 23B teacher gate-duty screen. Entry point exists only in the
 * teacher portal (guardian/student never see it; server also 403s).
 * No override UI, no free-text pickup, no offline queue, no checkout
 * auto-retry — server messages are shown verbatim.
 */
@Composable
fun GateDutyScreen(
    onBack: () -> Unit,
    viewModel: GateDutyViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var passCode by remember { mutableStateOf("") }
    var confirmCheckout by remember { mutableStateOf<GatePassDto?>(null) }
    var confirmUnknownCode by remember { mutableStateOf(false) }
    var selectedPickupId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.selectedStudentId) { selectedPickupId = null }

    P2Frame(
        title = stringResource(R.string.misc_gate_duty),
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        onRetry = { viewModel.load() }
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                P2SectionTitle(stringResource(R.string.misc_todays_gate_passes))
                TextButton(onClick = { viewModel.load() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.misc_refresh)) }
            }
        }
        if (!state.isLoading && state.passes.isEmpty() && state.error == null) {
            p2Empty(AppStrings.get(R.string.misc_no_gate_pass_today))
        }
        items(state.passes, key = { it.id }) { pass ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        pass.studentName ?: "-",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    P2Pill(
                        pass.statusBangla,
                        fg = if (pass.isWaiting) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val meta = listOfNotNull(
                    pass.className?.takeIf { it.isNotBlank() },
                    pass.studentRoll?.takeIf { it.isNotBlank() }
                        ?.let { AppStrings.get(R.string.misc_roll_value, bnDigits(it)) },
                    pass.passCode?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Pickup phone is shown exactly as the server returned it
                // (masked for teachers); never unmasked on the client.
                val pickup = listOfNotNull(
                    pass.pickupPersonName?.takeIf { it.isNotBlank() }
                        ?.let { AppStrings.get(R.string.misc_pickup_by, it) },
                    pass.pickupPersonRelation?.takeIf { it.isNotBlank() },
                    pass.pickupPersonPhone?.takeIf { it.isNotBlank() }
                        ?.let { bnDigits(it) }
                ).joinToString(" • ")
                if (pickup.isNotBlank()) {
                    Text(pickup, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                pass.pickedUpAt?.takeIf { it.isNotBlank() }?.let {
                    Text(AppStrings.get(R.string.misc_picked_up_at, bnDigits(it)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (pass.isWaiting) {
                    P2SaveButton(
                        text = stringResource(R.string.misc_check_out),
                        enabled = !state.isSaving && !pass.passCode.isNullOrBlank()
                    ) {
                        passCode = pass.passCode ?: ""
                        confirmCheckout = pass
                    }
                }
            }
        }

        item { P2SectionTitle(stringResource(R.string.misc_checkout_by_code)) }
        item {
            P2Card {
                P2TextField(stringResource(R.string.misc_pass_code), passCode, { passCode = it })
                Text(
                    stringResource(R.string.misc_wrong_code_lockout_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                P2SaveButton(
                    text = stringResource(R.string.misc_check_out),
                    enabled = !state.isSaving && passCode.isNotBlank()
                ) {
                    val match = state.passes.firstOrNull {
                        it.isWaiting &&
                            it.passCode?.equals(passCode.trim(), ignoreCase = true) == true
                    }
                    if (match != null) confirmCheckout = match
                    else confirmUnknownCode = true
                }
            }
        }

        item { P2SectionTitle(stringResource(R.string.misc_new_gate_pass)) }
        item {
            P2Card {
                P2Dropdown(
                    label = stringResource(R.string.misc_student_own_jamaat),
                    options = state.students.map { student ->
                        student.id to listOfNotNull(
                            student.displayName,
                            student.roll_number?.takeIf { it.isNotBlank() }
                                ?.let { AppStrings.get(R.string.misc_roll_value, bnDigits(it)) }
                        ).joinToString(" • ")
                    },
                    selectedValue = state.selectedStudentId,
                    onSelect = { viewModel.selectStudent(it) }
                )
                when {
                    state.pickupsLoading ->
                        Text(stringResource(R.string.misc_authorized_list_loading), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    state.selectedStudentId == null ->
                        Text(
                            stringResource(R.string.misc_select_student_pickup_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    state.pickups.isEmpty() ->
                        Text(
                            stringResource(R.string.misc_authorized_list_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    else -> {
                        // Read-only authorized list; selection only, no edit,
                        // and masked phone values are never sent back.
                        state.pickups.forEach { pickup ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        pickup.name ?: "-",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val sub = listOfNotNull(
                                        pickup.relation?.takeIf { it.isNotBlank() },
                                        pickup.phone?.takeIf { it.isNotBlank() }
                                            ?.let { bnDigits(it) },
                                        if (pickup.isPrimaryEmergency == true) AppStrings.get(R.string.misc_primary_emergency_contact) else null
                                    ).joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                RadioButton(
                                    selected = selectedPickupId == pickup.id,
                                    onClick = { selectedPickupId = pickup.id }
                                )
                            }
                        }
                        P2SaveButton(
                            text = stringResource(R.string.misc_create_gate_pass),
                            enabled = !state.isSaving && selectedPickupId != null
                        ) {
                            selectedPickupId?.let { viewModel.generate(it) }
                        }
                    }
                }
            }
        }
    }

    confirmCheckout?.let { pass ->
        AlertDialog(
            onDismissRequest = { confirmCheckout = null },
            title = { Text(stringResource(R.string.misc_confirm_checkout)) },
            text = {
                Text(
                    stringResource(R.string.misc_checkout_student_fragment, pass.studentName ?: stringResource(R.string.misc_student)) +
                        stringResource(R.string.misc_checkout_pickup_fragment, pass.pickupPersonName ?: stringResource(R.string.misc_authorized_person)) +
                        stringResource(R.string.misc_are_you_sure)
                )
            },
            confirmButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    val code = pass.passCode ?: passCode
                    confirmCheckout = null
                    viewModel.checkout(code)
                }) { Text(stringResource(R.string.misc_yes_check_out)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCheckout = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.misc_cancel)) }
            }
        )
    }

    if (confirmUnknownCode) {
        AlertDialog(
            onDismissRequest = { confirmUnknownCode = false },
            title = { Text(stringResource(R.string.misc_confirm_checkout)) },
            text = {
                Text(
                    stringResource(R.string.misc_checkout_with_code_fragment, passCode.trim()) +
                        stringResource(R.string.misc_wrong_code_lockout_confirm)
                )
            },
            confirmButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    confirmUnknownCode = false
                    viewModel.checkout(passCode)
                }) { Text(stringResource(R.string.misc_yes_check_out)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnknownCode = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.misc_cancel)) }
            }
        )
    }
}
