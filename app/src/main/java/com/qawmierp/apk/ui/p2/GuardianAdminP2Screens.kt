package com.qawmierp.apk.ui.p2

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.clickable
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

private val feedbackTypes get() = listOf(
    "GENERAL" to AppStrings.get(R.string.p2_feedback_type_general),
    "COMPLAINT" to AppStrings.get(R.string.p2_feedback_type_complaint),
    "SUGGESTION" to AppStrings.get(R.string.p2_feedback_type_suggestion),
    "APPOINTMENT" to AppStrings.get(R.string.p2_feedback_type_appointment)
)

private val urgencyOptions get() = listOf(
    "Normal" to AppStrings.get(R.string.p2_urgency_normal),
    "Important" to AppStrings.get(R.string.p2_urgency_important),
    "Urgent" to AppStrings.get(R.string.p2_urgency_urgent)
)

// ------------------------------------------------------------ guardian feedback

@Composable
fun GuardianFeedbackScreen(
    onBack: () -> Unit,
    viewModel: GuardianFeedbackViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var actionType by remember { mutableStateOf("GENERAL") }
    var urgency by remember { mutableStateOf("Normal") }

    LaunchedEffect(Unit) { viewModel.load() }

    val visibleItems = remember(state.items, state.selectedStudentId) {
        state.items.filter {
            state.selectedStudentId == null || it.student_id == state.selectedStudentId
        }
    }

    P2Frame(
        title = stringResource(R.string.p2_guardian_feedback_title),
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2Card {
                P2SectionTitle(stringResource(R.string.p2_new_application))
                P2Dropdown(
                    stringResource(R.string.p2_student),
                    state.children.map { it.id to it.displayName },
                    state.selectedStudentId,
                    { viewModel.selectChild(it) }
                )
                P2Dropdown(stringResource(R.string.p2_application_type), feedbackTypes, actionType, { actionType = it })
                P2Dropdown(stringResource(R.string.p2_urgency_level), urgencyOptions, urgency, { urgency = it })
                P2TextField(stringResource(R.string.p2_subject), subject, { subject = it })
                P2TextField(stringResource(R.string.p2_details), description, { description = it }, singleLine = false)
                P2SaveButton(stringResource(R.string.p2_submit_application), enabled = !state.isSaving) {
                    viewModel.submit(subject, description, actionType, urgency)
                }
            }
        }
        item { P2SectionTitle(stringResource(R.string.p2_my_applications)) }
        if (!state.isLoading && state.error == null && visibleItems.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_applications_for_student))
        }
        items(visibleItems, key = { it.id }) { item ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        item.subject ?: stringResource(R.string.p2_general_subject), Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    P2Pill(item.status_bangla ?: item.status ?: "-")
                }
                val sub = listOfNotNull(
                    item.type_bangla,
                    item.student_name?.takeIf { it.isNotBlank() },
                    item.class_name?.takeIf { it.isNotBlank() },
                    item.urgency_bangla,
                    item.created_at?.take(10)?.let { bnDigits(it) }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                item.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                item.official_response?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        stringResource(R.string.p2_official_response_value, it),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------- guardian documents

@Composable
fun GuardianDocumentsScreen(
    onBack: () -> Unit,
    viewModel: GuardianDocumentsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    P2Frame(
        title = stringResource(R.string.p2_id_card_and_certificates),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2Card {
                P2Dropdown(
                    stringResource(R.string.p2_student),
                    state.children.map { it.id to it.displayName },
                    state.selectedStudentId,
                    { viewModel.selectChild(it) }
                )
            }
        }
        item { P2SectionTitle(stringResource(R.string.p2_id_card)) }
        val selectedStudent = state.children.firstOrNull { it.id == state.selectedStudentId }
        if (!state.isLoading && state.error == null && state.cards.isEmpty() &&
            selectedStudent != null
        ) {
            // No server-issued card: show an app-generated card from the
            // student + madrasa data instead of a "no ID card" dead end.
            item {
                IdCardBlock(generatedIdCardData(selectedStudent, state.madrasa))
            }
        }
        if (!state.isLoading && state.error == null && state.cards.isEmpty() &&
            selectedStudent == null
        ) {
            p2Empty(AppStrings.get(R.string.p2_no_id_card_for_student))
        }
        items(state.cards, key = { it.id }) { card ->
            val owner = state.children.firstOrNull { it.id == card.student_id }
                ?: selectedStudent
            IdCardBlock(serverIdCardData(card, owner, state.madrasa, state.baseUrl))
        }
        item { P2SectionTitle(stringResource(R.string.p2_certificate)) }
        if (!state.isLoading && state.error == null && state.certificates.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_certificate_for_student))
        }
        items(state.certificates, key = { it.id }) { cert ->
            var showPreview by remember(cert.id) { mutableStateOf(false) }
            P2Card {
                Column(
                    Modifier.fillMaxWidth().clickable { showPreview = true }
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            cert.displayType ?: stringResource(R.string.p2_certificate), Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        cert.status?.let { P2Pill(it) }
                    }
                    val sub = listOfNotNull(
                        cert.displayStudentName,
                        cert.displayNumber?.let { stringResource(R.string.p2_certificate_number_value, it) },
                        cert.snapshot?.class_name,
                        cert.snapshot?.session_name,
                        cert.issue_date?.let { stringResource(R.string.p2_issue_value, bnDigits(it)) },
                        cert.purpose
                    ).joinToString(" • ")
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.p2_certificate_tap_to_view),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (showPreview) {
                val owner = state.children.firstOrNull { it.id == cert.student_id }
                    ?: selectedStudent
                CertificateDialog(
                    certificateDisplayData(cert, owner, state.madrasa, state.baseUrl)
                ) { showPreview = false }
            }
        }
    }
}

// -------------------------------------------------------------- admin read-only

@Composable
fun AdminStaffScreen(
    onBack: () -> Unit,
    viewModel: AdminStaffViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = stringResource(R.string.p2_teachers_and_staff),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_staff_found))
        }
        items(state.items, key = { it.id }) { staff ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { viewModel.toggleDetail(staff.id) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        staff.displayName, Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    staff.status?.let { P2Pill(it) }
                }
                val sub = listOfNotNull(
                    staff.designation, staff.department, staff.category, staff.phone
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.detailId == staff.id) {
                    val d = state.detail
                    if (d != null) {
                        Text(
                            stringResource(R.string.p2_details_value, d.displayName) +
                                (d.designation?.let { " • $it" } ?: "") +
                                (d.department?.let { " • $it" } ?: "") +
                                (d.category?.let { " • $it" } ?: "") +
                                (d.phone?.let { " • $it" } ?: "") +
                                (d.status?.let { " • $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface
                        )
                    } else if (!state.isLoading) {
                        Text(stringResource(R.string.p2_details_not_found), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSessionsScreen(
    onBack: () -> Unit,
    viewModel: AdminSessionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = stringResource(R.string.p2_academic_year_session),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_sessions_found))
        }
        items(state.items, key = { it.id }) { session ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { viewModel.toggleDetail(session.id) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        session.name, Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    if (session.is_active == true) P2Pill(stringResource(R.string.p2_status_active))
                    else session.status?.let { P2Pill(it) }
                }
                val sub = listOfNotNull(
                    session.code,
                    session.hijriYearText?.let { stringResource(R.string.p2_hijri_value, bnDigits(it)) },
                    session.start_date?.let { bnDigits(it) },
                    session.end_date?.let { bnDigits(it) }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.detailId == session.id) {
                    val d = state.detail
                    if (d != null) {
                        Text(
                            stringResource(R.string.p2_details_value, d.name) +
                                (d.code?.let { " • $it" } ?: "") +
                                (d.hijriYearText?.let { stringResource(R.string.p2_hijri_fragment, bnDigits(it)) } ?: "") +
                                (d.status?.let { " • $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface
                        )
                    } else if (!state.isLoading) {
                        Text(stringResource(R.string.p2_details_not_found), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminFeeStructuresScreen(
    onBack: () -> Unit,
    viewModel: AdminFeeStructuresViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = stringResource(R.string.p2_fee_structure),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_fee_structures_found))
        }
        items(state.items, key = { it.id }) { structure ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { viewModel.toggleDetail(structure.id) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        structure.name, Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    P2Pill(stringResource(R.string.p2_monthly_amount_value, fmtNum(structure.total_monthly_amount)))
                }
                val sub = listOfNotNull(
                    structure.class_name,
                    structure.student_category,
                    structure.total_onetime_amount?.let { stringResource(R.string.p2_onetime_amount_value, fmtNum(it)) }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val shown = if (state.detailId == structure.id) state.detail ?: structure
                else structure
                if (state.detailId == structure.id) {
                    if (shown.fee_structure_items.isEmpty()) {
                        Text(stringResource(R.string.p2_no_fee_items), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    shown.fee_structure_items.forEach { feeItem ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                feeItem.displayName, Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(R.string.p2_taka_amount_value, fmtNum(feeItem.amount)) +
                                    (feeItem.frequency?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminFeeWaiversScreen(
    onBack: () -> Unit,
    viewModel: AdminFeeWaiversViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = stringResource(R.string.p2_fee_waivers_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        item {
            Text(
                stringResource(R.string.p2_fee_waivers_read_only_note),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_fee_waivers))
        }
        items(state.items, key = { it.id }) { waiver ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        waiver.discount_type ?: stringResource(R.string.p2_discount), Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    waiver.status?.let { P2Pill(it) }
                }
                val sub = listOfNotNull(
                    waiver.value?.let { stringResource(R.string.p2_amount_value, fmtNum(it)) },
                    waiver.reason,
                    waiver.created_at?.take(10)?.let { bnDigits(it) }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
