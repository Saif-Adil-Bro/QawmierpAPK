package com.qawmierp.apk.ui.gate

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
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
import com.qawmierp.apk.ui.portal.WebColors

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
    val state by viewModel.state.collectAsState()
    var passCode by remember { mutableStateOf("") }
    var confirmCheckout by remember { mutableStateOf<GatePassDto?>(null) }
    var confirmUnknownCode by remember { mutableStateOf(false) }
    var selectedPickupId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.selectedStudentId) { selectedPickupId = null }

    P2Frame(
        title = "গেট ডিউটি",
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
                P2SectionTitle("আজকের গেট পাস")
                TextButton(onClick = { viewModel.load() }) { Text("হালনাগাদ করুন") }
            }
        }
        if (!state.isLoading && state.passes.isEmpty() && state.error == null) {
            p2Empty("আজ কোনো গেট পাস নেই।")
        }
        items(state.passes, key = { it.id }) { pass ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        pass.studentName ?: "-",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        color = WebColors.Slate900
                    )
                    P2Pill(
                        pass.statusBangla,
                        fg = if (pass.isWaiting) WebColors.Emerald700 else WebColors.Slate500
                    )
                }
                val meta = listOfNotNull(
                    pass.className?.takeIf { it.isNotBlank() },
                    pass.studentRoll?.takeIf { it.isNotBlank() }
                        ?.let { "রোল ${bnDigits(it)}" },
                    pass.passCode?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, fontSize = 12.sp, color = WebColors.Slate500)
                }
                // Pickup phone is shown exactly as the server returned it
                // (masked for teachers); never unmasked on the client.
                val pickup = listOfNotNull(
                    pass.pickupPersonName?.takeIf { it.isNotBlank() }
                        ?.let { "নিতে আসবেন: $it" },
                    pass.pickupPersonRelation?.takeIf { it.isNotBlank() },
                    pass.pickupPersonPhone?.takeIf { it.isNotBlank() }
                        ?.let { bnDigits(it) }
                ).joinToString(" • ")
                if (pickup.isNotBlank()) {
                    Text(pickup, fontSize = 12.sp, color = WebColors.Slate800)
                }
                pass.pickedUpAt?.takeIf { it.isNotBlank() }?.let {
                    Text("নিয়ে গেছেন: ${bnDigits(it)}", fontSize = 12.sp, color = WebColors.Slate500)
                }
                if (pass.isWaiting) {
                    P2SaveButton(
                        text = "চেক-আউট করুন",
                        enabled = !state.isSaving && !pass.passCode.isNullOrBlank()
                    ) {
                        passCode = pass.passCode ?: ""
                        confirmCheckout = pass
                    }
                }
            }
        }

        item { P2SectionTitle("কোড দিয়ে চেক-আউট") }
        item {
            P2Card {
                P2TextField("পাস কোড", passCode, { passCode = it })
                Text(
                    "ভুল কোড বারবার দিলে সার্ভার সাময়িকভাবে চেক-আউট বন্ধ করে দেবে।",
                    fontSize = 11.sp, color = WebColors.Slate500
                )
                P2SaveButton(
                    text = "চেক-আউট করুন",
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

        item { P2SectionTitle("নতুন গেট পাস") }
        item {
            P2Card {
                P2Dropdown(
                    label = "শিক্ষার্থী (নিজের জামাত)",
                    options = state.students.map { student ->
                        student.id to listOfNotNull(
                            student.displayName,
                            student.roll_number?.takeIf { it.isNotBlank() }
                                ?.let { "রোল ${bnDigits(it)}" }
                        ).joinToString(" • ")
                    },
                    selectedValue = state.selectedStudentId,
                    onSelect = { viewModel.selectStudent(it) }
                )
                when {
                    state.pickupsLoading ->
                        Text("অনুমোদিত তালিকা লোড হচ্ছে…", fontSize = 12.sp, color = WebColors.Slate500)
                    state.selectedStudentId == null ->
                        Text(
                            "শিক্ষার্থী বাছলে তার অনুমোদিত নিতে-আসা ব্যক্তিদের তালিকা দেখাবে।",
                            fontSize = 12.sp, color = WebColors.Slate500
                        )
                    state.pickups.isEmpty() ->
                        Text(
                            "এই শিক্ষার্থীর অনুমোদিত তালিকা খালি। তালিকা যোগ/বদল ওয়েব থেকে অ্যাডমিন করবেন।",
                            fontSize = 12.sp, color = WebColors.Slate500
                        )
                    else -> {
                        // Read-only authorized list; selection only, no edit,
                        // and masked phone values are never sent back.
                        state.pickups.forEach { pickup ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        pickup.name ?: "-",
                                        fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                        color = WebColors.Slate900
                                    )
                                    val sub = listOfNotNull(
                                        pickup.relation?.takeIf { it.isNotBlank() },
                                        pickup.phone?.takeIf { it.isNotBlank() }
                                            ?.let { bnDigits(it) },
                                        if (pickup.isPrimaryEmergency == true) "প্রধান জরুরি যোগাযোগ" else null
                                    ).joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                                    }
                                }
                                RadioButton(
                                    selected = selectedPickupId == pickup.id,
                                    onClick = { selectedPickupId = pickup.id }
                                )
                            }
                        }
                        P2SaveButton(
                            text = "গেট পাস তৈরি করুন",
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
            title = { Text("চেক-আউট নিশ্চিত করুন") },
            text = {
                Text(
                    "${pass.studentName ?: "শিক্ষার্থী"}-কে " +
                        "${pass.pickupPersonName ?: "অনুমোদিত ব্যক্তি"}-এর কাছে দেওয়া হবে। " +
                        "নিশ্চিত তো?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val code = pass.passCode ?: passCode
                    confirmCheckout = null
                    viewModel.checkout(code)
                }) { Text("হ্যাঁ, চেক-আউট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmCheckout = null }) { Text("বাতিল") }
            }
        )
    }

    if (confirmUnknownCode) {
        AlertDialog(
            onDismissRequest = { confirmUnknownCode = false },
            title = { Text("চেক-আউট নিশ্চিত করুন") },
            text = {
                Text(
                    "কোড ${passCode.trim()} দিয়ে চেক-আউট করা হবে। " +
                        "ভুল কোড হলে তা লকআউটের হিসাবে যোগ হবে। নিশ্চিত তো?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnknownCode = false
                    viewModel.checkout(passCode)
                }) { Text("হ্যাঁ, চেক-আউট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnknownCode = false }) { Text("বাতিল") }
            }
        )
    }
}
