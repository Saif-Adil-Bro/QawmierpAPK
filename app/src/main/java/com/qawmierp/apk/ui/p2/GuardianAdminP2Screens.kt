package com.qawmierp.apk.ui.p2

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.ui.portal.WebColors

private val feedbackTypes = listOf(
    "GENERAL" to "সাধারণ আবেদন",
    "COMPLAINT" to "অভিযোগ",
    "SUGGESTION" to "পরামর্শ",
    "APPOINTMENT" to "মুহতামিম/শিক্ষক সাক্ষাতকার"
)

private val urgencyOptions = listOf(
    "Normal" to "সাধারণ",
    "Important" to "জরুরি",
    "Urgent" to "অতি জরুরি"
)

// ------------------------------------------------------------ guardian feedback

@Composable
fun GuardianFeedbackScreen(
    onBack: () -> Unit,
    viewModel: GuardianFeedbackViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var actionType by remember { mutableStateOf("GENERAL") }
    var urgency by remember { mutableStateOf("Normal") }

    LaunchedEffect(Unit) { viewModel.load() }

    val visibleItems = state.items.filter {
        state.selectedStudentId == null || it.student_id == state.selectedStudentId
    }

    P2Frame(
        title = "অভিভাবক আবেদন ও মতামত",
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2Card {
                P2SectionTitle("নতুন আবেদন")
                P2Dropdown(
                    "শিক্ষার্থী",
                    state.children.map { it.id to it.displayName },
                    state.selectedStudentId,
                    { viewModel.selectChild(it) }
                )
                P2Dropdown("আবেদনের ধরন", feedbackTypes, actionType, { actionType = it })
                P2Dropdown("জরুরি মাত্রা", urgencyOptions, urgency, { urgency = it })
                P2TextField("বিষয়", subject, { subject = it })
                P2TextField("বিস্তারিত", description, { description = it }, singleLine = false)
                P2SaveButton("আবেদন জমা দিন", enabled = !state.isSaving) {
                    viewModel.submit(subject, description, actionType, urgency)
                }
            }
        }
        item { P2SectionTitle("আমার আবেদনসমূহ") }
        if (!state.isLoading && state.error == null && visibleItems.isEmpty()) {
            p2Empty("এই শিক্ষার্থীর জন্য কোনো আবেদন নেই।")
        }
        items(visibleItems, key = { it.id }) { item ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        item.subject ?: "সাধারণ বিষয়", Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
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
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                item.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 12.sp, color = WebColors.Slate800)
                }
                item.official_response?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        "কর্তৃপক্ষের উত্তর: $it",
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        color = WebColors.Emerald700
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
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    P2Frame(
        title = "আইডি কার্ড ও সনদ",
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2Card {
                P2Dropdown(
                    "শিক্ষার্থী",
                    state.children.map { it.id to it.displayName },
                    state.selectedStudentId,
                    { viewModel.selectChild(it) }
                )
            }
        }
        item { P2SectionTitle("আইডি কার্ড") }
        if (!state.isLoading && state.error == null && state.cards.isEmpty()) {
            p2Empty("এই শিক্ষার্থীর কোনো আইডি কার্ড নেই।")
        }
        items(state.cards, key = { it.id }) { card ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        card.snapshot?.student_name ?: card.card_number ?: "আইডি কার্ড",
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    P2Pill(card.status ?: "-")
                }
                val sub = listOfNotNull(
                    card.card_number?.let { "কার্ড নম্বর: $it" },
                    card.student_number?.let { "শিক্ষার্থী নম্বর: $it" },
                    card.snapshot?.class_name,
                    card.snapshot?.rollText?.let { "রোল: ${bnDigits(it)}" },
                    card.snapshot?.session_name,
                    card.issue_date?.let { "ইস্যু: ${bnDigits(it)}" },
                    card.expiry_date?.let { "মেয়াদ: ${bnDigits(it)}" }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
            }
        }
        item { P2SectionTitle("সনদ") }
        if (!state.isLoading && state.error == null && state.certificates.isEmpty()) {
            p2Empty("এই শিক্ষার্থীর কোনো সনদ নেই।")
        }
        items(state.certificates, key = { it.id }) { cert ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        cert.displayType ?: "সনদ", Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    cert.status?.let { P2Pill(it) }
                }
                val sub = listOfNotNull(
                    cert.displayStudentName,
                    cert.displayNumber?.let { "সনদ নম্বর: $it" },
                    cert.snapshot?.class_name,
                    cert.snapshot?.session_name,
                    cert.issue_date?.let { "ইস্যু: ${bnDigits(it)}" },
                    cert.purpose
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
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
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = "শিক্ষক ও স্টাফ",
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty("কোনো স্টাফ পাওয়া যায়নি।")
        }
        items(state.items, key = { it.id }) { staff ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth().clickable { viewModel.toggleDetail(staff.id) }
                ) {
                    Text(
                        staff.displayName, Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    staff.status?.let { P2Pill(it) }
                }
                val sub = listOfNotNull(
                    staff.designation, staff.department, staff.category, staff.phone
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                if (state.detailId == staff.id) {
                    val d = state.detail
                    if (d != null) {
                        Text(
                            "বিস্তারিত: ${d.displayName}" +
                                (d.designation?.let { " • $it" } ?: "") +
                                (d.department?.let { " • $it" } ?: "") +
                                (d.category?.let { " • $it" } ?: "") +
                                (d.phone?.let { " • $it" } ?: "") +
                                (d.status?.let { " • $it" } ?: ""),
                            fontSize = 12.sp, color = WebColors.Slate800
                        )
                    } else if (!state.isLoading) {
                        Text("বিস্তারিত পাওয়া যায়নি।", fontSize = 12.sp, color = WebColors.Slate500)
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
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = "শিক্ষাবর্ষ / সেশন",
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty("কোনো সেশন পাওয়া যায়নি।")
        }
        items(state.items, key = { it.id }) { session ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth().clickable { viewModel.toggleDetail(session.id) }
                ) {
                    Text(
                        session.name, Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    if (session.is_active == true) P2Pill("চলমান")
                    else session.status?.let { P2Pill(it) }
                }
                val sub = listOfNotNull(
                    session.code,
                    session.hijriYearText?.let { "হিজরি: ${bnDigits(it)}" },
                    session.start_date?.let { bnDigits(it) },
                    session.end_date?.let { bnDigits(it) }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                if (state.detailId == session.id) {
                    val d = state.detail
                    if (d != null) {
                        Text(
                            "বিস্তারিত: ${d.name}" +
                                (d.code?.let { " • $it" } ?: "") +
                                (d.hijriYearText?.let { " • হিজরি ${bnDigits(it)}" } ?: "") +
                                (d.status?.let { " • $it" } ?: ""),
                            fontSize = 12.sp, color = WebColors.Slate800
                        )
                    } else if (!state.isLoading) {
                        Text("বিস্তারিত পাওয়া যায়নি।", fontSize = 12.sp, color = WebColors.Slate500)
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
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = "ফি কাঠামো",
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty("কোনো ফি কাঠামো পাওয়া যায়নি।")
        }
        items(state.items, key = { it.id }) { structure ->
            P2Card {
                Row(
                    Modifier.fillMaxWidth().clickable { viewModel.toggleDetail(structure.id) }
                ) {
                    Text(
                        structure.name, Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    P2Pill("মাসিক ৳${fmtNum(structure.total_monthly_amount)}")
                }
                val sub = listOfNotNull(
                    structure.class_name,
                    structure.student_category,
                    structure.total_onetime_amount?.let { "এককালীন ৳${fmtNum(it)}" }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                val shown = if (state.detailId == structure.id) state.detail ?: structure
                else structure
                if (state.detailId == structure.id) {
                    if (shown.fee_structure_items.isEmpty()) {
                        Text("কোনো ফি খাত নেই।", fontSize = 12.sp, color = WebColors.Slate500)
                    }
                    shown.fee_structure_items.forEach { feeItem ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                feeItem.displayName, Modifier.weight(1f),
                                fontSize = 12.sp, color = WebColors.Slate800
                            )
                            Text(
                                "৳${fmtNum(feeItem.amount)}" +
                                    (feeItem.frequency?.let { " • $it" } ?: ""),
                                fontSize = 12.sp, color = WebColors.Slate500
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
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }
    P2Frame(
        title = "ফি ছাড় ও মওকুফ",
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { viewModel.load() }
    ) {
        item {
            Text(
                "শুধু দেখার জন্য। ছাড় বা মওকুফের জন্য শিক্ষার্থীর ফি আদায় ফর্ম ব্যবহার করুন।",
                fontSize = 12.sp, color = WebColors.Slate500
            )
        }
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty("কোনো ছাড় বা মওকুফ নেই।")
        }
        items(state.items, key = { it.id }) { waiver ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        waiver.discount_type ?: "ছাড়", Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    waiver.status?.let { P2Pill(it) }
                }
                val sub = listOfNotNull(
                    waiver.value?.let { "পরিমাণ: ${fmtNum(it)}" },
                    waiver.reason,
                    waiver.created_at?.take(10)?.let { bnDigits(it) }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
            }
        }
    }
}
