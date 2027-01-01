package com.qawmierp.apk.ui.portal

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.attendanceStats
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.ui.components.AttendanceRing
import com.qawmierp.apk.ui.components.HeroAmberPill
import com.qawmierp.apk.ui.components.HeroChip
import com.qawmierp.apk.ui.components.MadrasaIdentityBlock
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.PortalSkeleton
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiDrawerItem
import com.qawmierp.apk.ui.components.QawmiHeaderIconButton
import com.qawmierp.apk.ui.components.QawmiHeroCard
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.RoutineCarousel
import com.qawmierp.apk.ui.components.hifzManzilText
import com.qawmierp.apk.ui.components.hifzSabakText
import com.qawmierp.apk.ui.components.hifzSabqiText
import com.qawmierp.apk.ui.navigation.Routes
import com.qawmierp.apk.ui.theme.QawmiPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SNav(val labelRes: Int, val icon: ImageVector, val route: String?)

// Mirrors web PortalNav.tsx
private val studentDrawer = listOf(
    SNav(R.string.portal_dashboard_overview, Icons.Default.Dashboard, Routes.STUDENT_PORTAL),
    SNav(R.string.portal_daily_attendance_record, Icons.Default.CalendarMonth, Routes.STUDENT_ATTENDANCE),
    SNav(R.string.portal_hifz_kitabat_progress, Icons.Default.School, Routes.STUDENT_ACADEMIC),
    SNav(R.string.portal_exam_result_sheet, Icons.Default.EmojiEvents, Routes.STUDENT_EXAMS),
    SNav(R.string.portal_fee_payment_history, Icons.Default.CreditCard, Routes.FEES),
    SNav(R.string.portal_weekly_class_routine, Icons.Default.Schedule, Routes.STUDENT_ROUTINE),
    SNav(R.string.portal_assignments_homework, Icons.Default.Assignment, Routes.STUDENT_ASSIGNMENTS),
    SNav(R.string.portal_holiday_list, Icons.Default.EventBusy, Routes.STUDENT_HOLIDAYS),
    SNav(R.string.portal_messages, Icons.Default.Chat, Routes.MESSAGES),
    SNav(R.string.portal_application_feedback, Icons.Default.Feedback, Routes.GUARDIAN_FEEDBACK),
    SNav(R.string.portal_id_card_certificate, Icons.Default.Badge, Routes.GUARDIAN_DOCUMENTS),
    SNav(R.string.portal_madrasa_notice_board, Icons.Default.Notifications, Routes.NOTIFICATIONS),
)

private data class QuickItem(
    val titleRes: Int,
    val subRes: Int,
    val icon: ImageVector,
    val route: String?,
    val tint: QawmiTint
)

// Template quick-menu order with its harmonious category tints.
private val quickItems = listOf(
    QuickItem(R.string.portal_daily_attendance, R.string.portal_monthly_attendance, Icons.Default.CalendarMonth, Routes.STUDENT_ATTENDANCE, QawmiTint.Emerald),
    QuickItem(R.string.portal_hifz_and_lessons, R.string.portal_sabak_amukhta, Icons.Default.School, Routes.STUDENT_ACADEMIC, QawmiTint.Teal),
    QuickItem(R.string.portal_exam_results, R.string.portal_marksheet_merit, Icons.Default.EmojiEvents, Routes.STUDENT_EXAMS, QawmiTint.Amber),
    QuickItem(R.string.portal_fee_and_receipts, R.string.portal_payment_history, Icons.Default.CreditCard, Routes.FEES, QawmiTint.Sky),
    QuickItem(R.string.portal_class_routine, R.string.portal_weekly_schedule, Icons.Default.Schedule, Routes.STUDENT_ROUTINE, QawmiTint.Indigo),
    QuickItem(R.string.portal_assignments, R.string.portal_homework, Icons.Default.Assignment, Routes.STUDENT_ASSIGNMENTS, QawmiTint.Violet),
    QuickItem(R.string.portal_holiday_list, R.string.portal_holiday_opening_dates, Icons.Default.EventBusy, Routes.STUDENT_HOLIDAYS, QawmiTint.Rose),
    QuickItem(R.string.portal_messages, R.string.portal_message_teachers_office, Icons.Default.Chat, Routes.MESSAGES, QawmiTint.Cyan),
    QuickItem(R.string.portal_application_feedback, R.string.portal_guardian_application, Icons.Default.Feedback, Routes.GUARDIAN_FEEDBACK, QawmiTint.Orange),
    QuickItem(R.string.portal_id_card_certificate, R.string.portal_view_card_certificate, Icons.Default.Badge, Routes.GUARDIAN_DOCUMENTS, QawmiTint.Emerald),
)

private val quickItemRows = quickItems.chunked(2)

private fun bn(s: String): String = s.map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

/**
 * Guardian & student home in the template design (2027-01-01): gradient
 * hero with diamond pattern, running-routine carousel, 2×2 KPI bento
 * and tinted quick menu. Data, routes and loading behaviour unchanged.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentPortalScreen(
    onNavigate: (String) -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.studentState.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val messagingUnread by viewModel.messagingUnread.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val portal = state.data
    val student = portal?.active_student
    var showAdmissionDetails by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadStudentPortal() }

    // Attendance counts remembered, not recomputed on every recomposition.
    // Same formula as web attendanceStats: Leave excluded from the rate.
    val attendance = remember(portal?.attendance) {
        attendanceStats((portal?.attendance ?: emptyList()).map { it.status })
    }
    val todayRoutines = remember(portal?.routines) {
        RoutineDays.todayRoutines(portal?.routines ?: emptyList())
    }
    val presentToday = remember(portal?.attendance) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        (portal?.attendance ?: emptyList()).any {
            it.date.startsWith(today) &&
                it.status.trim().lowercase() in setOf("present", "late")
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                // Template drawer: 80% wide, max 300dp, header surface.
                modifier = Modifier.fillMaxWidth(0.8f).widthIn(max = 300.dp),
                drawerContainerColor = MaterialTheme.colorScheme.inverseSurface,
                drawerShape = RoundedCornerShape(0.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MadrasaIdentityBlock(
                        madrasaName = portal?.madrasa?.name,
                        madrasaAddress = portal?.madrasa?.address,
                        madrasaLogoUrl = portal?.madrasa?.logo_url,
                        fallbackTitle = stringResource(R.string.portal_qawmi_erp),
                        fallbackSubtitle = stringResource(
                            R.string.portal_guardian_student_portal
                        ),
                        logoSize = 40.dp,
                        subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    QawmiHeaderIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = null,
                        onClick = { scope.launch { drawerState.close() } }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    studentDrawer.forEachIndexed { i, item ->
                        QawmiDrawerItem(
                            icon = item.icon,
                            label = stringResource(item.labelRes),
                            active = i == 0,
                            badgeCount = when (item.route) {
                                Routes.MESSAGES -> messagingUnread
                                Routes.NOTIFICATIONS -> unreadCount
                                else -> 0
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                item.route?.takeIf { it != Routes.STUDENT_PORTAL }
                                    ?.let(onNavigate)
                            }
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QawmiHeaderIconButton(
                                icon = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.portal_open_menu),
                                onClick = { scope.launch { drawerState.open() } }
                            )
                            Spacer(Modifier.width(4.dp))
                            val studentLine = listOfNotNull(
                                student?.displayName?.takeIf { it.isNotBlank() },
                                student?.displayClassName?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            MadrasaIdentityBlock(
                                madrasaName = portal?.madrasa?.name,
                                madrasaAddress = portal?.madrasa?.address,
                                madrasaLogoUrl = portal?.madrasa?.logo_url,
                                fallbackTitle = stringResource(
                                    R.string.portal_guardian_student_portal
                                ),
                                fallbackSubtitle = studentLine.ifBlank {
                                    stringResource(
                                        R.string.portal_guardian_student_portal
                                    )
                                },
                                logoSize = 36.dp,
                                modifier = Modifier.weight(1f)
                            )
                            QawmiHeaderIconButton(
                                icon = Icons.Default.Notifications,
                                contentDescription = stringResource(R.string.portal_notifications),
                                onClick = { onNavigate(Routes.NOTIFICATIONS) },
                                badgeCount = unreadCount
                            )
                            QawmiHeaderIconButton(
                                icon = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.portal_refresh),
                                onClick = { viewModel.loadStudentPortal(forceRefresh = true) }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (state.isOfflineCache) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(12.dp)
                        ) {
                            Text(
                                stringResource(R.string.portal_offline_cache_notice),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (state.isLoading && portal == null) {
                    item { PortalSkeleton() }
                } else if (state.isLoading) {
                    item {
                        LinearProgressIndicator(
                            Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                state.error?.let { err ->
                    item {
                        QawmiCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ) {
                            Text(
                                err,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            QawmiPrimaryButton(
                                text = stringResource(R.string.portal_retry),
                                onClick = { viewModel.loadStudentPortal(forceRefresh = true) }
                            )
                        }
                    }
                }

                if (portal != null) {
                    if (portal.students.size > 1) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stringResource(
                                        R.string.portal_select_child,
                                        bn(portal.students.size.toString())
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(portal.students) { child ->
                                        val sel = child.id == student?.id
                                        Box(
                                            Modifier.clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (sel) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surface
                                                )
                                                .border(
                                                    1.dp,
                                                    if (sel) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .heightIn(min = 48.dp)
                                                .clickable { viewModel.loadStudentPortal(child.id) }
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                child.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (sel) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---- Student hero (template gradient + pattern) ----
                    student?.let { st ->
                        item {
                            QawmiHeroCard(
                                modifier = Modifier.clickable {
                                    showAdmissionDetails = true
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box {
                                        Box(
                                            Modifier
                                                .size(66.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                                        listOf(QawmiPalette.Brand100, Color.White)
                                                    )
                                                )
                                                .padding(2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            PersonAvatar(
                                                name = st.displayName,
                                                photoUrl = st.photo_url,
                                                size = 62.dp,
                                                shape = RoundedCornerShape(14.dp),
                                                containerColor = QawmiPalette.Brand50,
                                                contentColor = QawmiPalette.Brand800
                                            )
                                        }
                                        if (presentToday) {
                                            Box(
                                                Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .offset(x = 3.dp, y = 3.dp)
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(QawmiPalette.Brand400)
                                                    .border(2.dp, QawmiPalette.Brand700, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = stringResource(
                                                        R.string.portal_today_present
                                                    ),
                                                    tint = QawmiPalette.Brand900,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            HeroAmberPill(
                                                stringResource(R.string.portal_regular_student)
                                            )
                                            if (presentToday) {
                                                Text(
                                                    stringResource(R.string.portal_today_present),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = QawmiPalette.Brand100,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color.White.copy(alpha = 0.10f))
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            st.displayName,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 19.sp,
                                            lineHeight = 25.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            HeroChip(
                                                stringResource(
                                                    R.string.portal_roll_chip,
                                                    bn(st.roll_number ?: "-")
                                                )
                                            )
                                            HeroChip(
                                                stringResource(
                                                    R.string.portal_jamaat_chip,
                                                    st.displayClassName ?: "-"
                                                )
                                            )
                                            st.displayId?.let { HeroChip(bn(it)) }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        stringResource(
                                            R.string.portal_view_admission_details
                                        ),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // ---- Nigran / jimmadar ustad (when assigned) ----
                    portal.class_teacher?.name?.takeIf { it.isNotBlank() }
                        ?.let { teacherName ->
                            item {
                                QawmiCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        QawmiIconTile(
                                            Icons.Default.School, QawmiTint.Emerald
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                stringResource(
                                                    R.string.portal_class_teacher
                                                ),
                                                fontSize = 11.5.sp,
                                                lineHeight = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme
                                                    .colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                teacherName,
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme
                                                    .colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        portal.class_teacher?.designation
                                            ?.takeIf { it.isNotBlank() }?.let {
                                                QawmiBadge(it, tint = QawmiTint.Emerald)
                                            }
                                    }
                                }
                            }
                        }

                    // ---- Running routine carousel (existing routine data) ----
                    if (todayRoutines.isNotEmpty()) {
                        item {
                            RoutineCarousel(
                                routines = todayRoutines,
                                onViewAll = { onNavigate(Routes.STUDENT_ROUTINE) }
                            )
                        }
                    }

                    // ---- KPI bento 2×2 (template) ----
                    val present = attendance.present
                    val absent = attendance.absent
                    val pct = attendance.percentage ?: 0
                    val paid = portal.total_paid
                    val due = portal.total_due
                    val latestHifz = portal.hifz_logs.firstOrNull()
                    val latestExam = portal.exam_results.firstOrNull()

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            QawmiSectionHeader(
                                title = stringResource(R.string.portal_overview_progress)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Attendance with mini ring
                                QawmiCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(Routes.STUDENT_ATTENDANCE) }
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QawmiIconTile(
                                            Icons.Default.CalendarMonth, QawmiTint.Emerald
                                        )
                                        AttendanceRing(progress = pct / 100f)
                                    }
                                    KpiLabel(stringResource(R.string.portal_attendance_rate))
                                    KpiValue("${bn(pct.toString())}%")
                                    KpiSub(
                                        "${stringResource(R.string.portal_present)} " +
                                            "${bn(present.toString())} • " +
                                            "${stringResource(R.string.portal_absent)} " +
                                            bn(absent.toString())
                                    )
                                }
                                // Running sabak
                                QawmiCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(Routes.STUDENT_ACADEMIC) }
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QawmiIconTile(Icons.Default.MenuBook, QawmiTint.Teal)
                                        student?.displayClassName?.let {
                                            QawmiBadge(it, tint = QawmiTint.Teal)
                                        }
                                    }
                                    KpiLabel(stringResource(R.string.portal_current_sabak_lessons))
                                    Text(
                                        latestHifz?.let { hifzSabakText(it) }
                                            ?: stringResource(R.string.portal_sabak_not_recorded),
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    latestHifz?.let {
                                        KpiSub(
                                            stringResource(
                                                R.string.portal_sabqi_manzil,
                                                hifzSabqiText(it), hifzManzilText(it)
                                            )
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Due fee
                                QawmiCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(Routes.FEES) }
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QawmiIconTile(
                                            Icons.Default.AccountBalanceWallet, QawmiTint.Sky
                                        )
                                        QawmiBadge(
                                            text = stringResource(
                                                if (due > 0) R.string.portal_due_badge
                                                else R.string.portal_paid_badge
                                            ),
                                            tint = if (due > 0) QawmiTint.Rose
                                            else QawmiTint.Emerald
                                        )
                                    }
                                    KpiLabel(stringResource(R.string.portal_due_fee))
                                    KpiValue(
                                        stringResource(
                                            R.string.portal_taka_amount,
                                            bn(due.toLong().toString())
                                        )
                                    )
                                    Text(
                                        when {
                                            portal.fee_invoices.isEmpty() ->
                                                stringResource(R.string.portal_fee_not_set)
                                            due > 0 -> stringResource(
                                                R.string.portal_paid_fee
                                            ) + ": " + stringResource(
                                                R.string.portal_taka_amount,
                                                bn(paid.toLong().toString())
                                            )
                                            else -> stringResource(R.string.portal_no_due_paid)
                                        },
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (due > 0) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                // Latest exam result
                                QawmiCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(Routes.STUDENT_EXAMS) }
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QawmiIconTile(
                                            Icons.Default.EmojiEvents, QawmiTint.Amber
                                        )
                                        latestExam?.grade?.takeIf { it.isNotBlank() }?.let {
                                            QawmiBadge(it, tint = QawmiTint.Amber)
                                        }
                                    }
                                    KpiLabel(stringResource(R.string.portal_latest_exam_result))
                                    if (latestExam != null) {
                                        KpiValue(
                                            "${bn((latestExam.marks_obtained?.toInt() ?: 0).toString())}" +
                                                "/${bn((latestExam.total_marks?.toInt() ?: 0).toString())}"
                                        )
                                        KpiSub(
                                            listOfNotNull(
                                                latestExam.exam_name,
                                                latestExam.subject_name
                                            ).joinToString(" • ")
                                                .ifBlank { stringResource(R.string.portal_exam) }
                                        )
                                    } else {
                                        Text(
                                            stringResource(R.string.portal_awaiting_publication),
                                            fontSize = 15.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        KpiSub(stringResource(R.string.portal_no_exam_result_yet))
                                    }
                                }
                            }
                        }
                    }

                    // ---- Quick menu 2-col tinted (template) ----
                    item {
                        QawmiSectionHeader(
                            title = stringResource(R.string.portal_quick_menu),
                            action = {
                                Text(
                                    stringResource(
                                        R.string.portal_services_count,
                                        bn(quickItems.size.toString())
                                    ),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                    items(quickItemRows) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { q ->
                                QawmiCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = q.route?.let { route -> { onNavigate(route) } }
                                ) {
                                    QawmiIconTile(q.icon, q.tint)
                                    Text(
                                        stringResource(q.titleRes),
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        stringResource(q.subRes),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    if (portal.notices.isNotEmpty()) {
                        item {
                            QawmiSectionHeader(
                                title = stringResource(R.string.portal_madrasa_notice_board),
                                icon = Icons.Default.Notifications,
                                iconTint = QawmiTint.Amber
                            )
                        }
                        items(portal.notices.take(5)) { n ->
                            QawmiCard {
                                Text(
                                    n.title,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                n.content?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdmissionDetails && student != null) {
        AdmissionDetailsSheet(
            student = student,
            onDismiss = { showAdmissionDetails = false }
        )
    }
}

@Composable
private fun KpiLabel(text: String) {
    Text(
        text,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun KpiValue(text: String) {
    Text(
        text,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun KpiSub(text: String) {
    Text(
        text,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Admission details for the active student (hero tap). Only fields the
 * server actually sent are shown; when nothing beyond the identity
 * header exists, a clear "no information" line shows instead of blanks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdmissionDetailsSheet(student: StudentDto, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.portal_admission_details),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PersonAvatar(
                    name = student.displayName,
                    photoUrl = student.photo_url,
                    size = 56.dp,
                    shape = RoundedCornerShape(14.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        student.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val identityLine = listOfNotNull(
                        student.displayId?.let {
                            stringResource(R.string.portal_student_id_label) + ": " + bn(it)
                        },
                        student.roll_number?.takeIf { it.isNotBlank() }?.let {
                            stringResource(R.string.portal_roll) + ": " + bn(it)
                        },
                        student.displayClassName?.let {
                            stringResource(R.string.portal_jamaat) + ": " + it
                        }
                    ).joinToString(" • ")
                    if (identityLine.isNotBlank()) {
                        Text(
                            identityLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val guardianLine = listOfNotNull(
                student.guardian_name?.takeIf { it.isNotBlank() },
                student.guardian_relation?.takeIf { it.isNotBlank() }
                    ?.let { "($it)" }
            ).joinToString(" ").ifBlank { null }
            val rows = listOfNotNull(
                student.admission_date?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_admission_date to bn(it)
                },
                student.session_name?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_session to it
                },
                student.father_name?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_father_name to it
                },
                student.mother_name?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_mother_name to it
                },
                guardianLine?.let { R.string.portal_guardian to it },
                student.parent_phone?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_guardian_phone to bn(it)
                },
                student.address?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_address to it
                },
                student.residential_status?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_residential_status to it
                },
                student.previous_madrasa?.takeIf { it.isNotBlank() }?.let {
                    R.string.portal_previous_madrasa to it
                }
            )
            if (rows.isEmpty()) {
                Text(
                    stringResource(R.string.portal_no_info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rows.forEach { (labelRes, value) ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            stringResource(labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.42f)
                        )
                        Text(
                            value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(0.58f)
                        )
                    }
                }
            }
        }
    }
}
