package com.qawmierp.apk.ui.dashboard

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.i18n.formatBanglaCurrency
import com.qawmierp.apk.core.i18n.toBanglaNumber
import com.qawmierp.apk.core.i18n.translateRoleToBangla
import com.qawmierp.apk.ui.components.AdminPanelHeader
import com.qawmierp.apk.ui.components.PortalSkeleton
import com.qawmierp.apk.ui.components.QawmiHeroCard
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.theme.QawmiPalette
import com.qawmierp.apk.ui.components.ResponsiveGrid
import com.qawmierp.apk.ui.navigation.Routes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Categorical accent resolved to theme tokens at composition time. */
private enum class Accent { Primary, Secondary, Tertiary, Error, Neutral }

private data class AccentColors(val container: Color, val onContainer: Color, val strong: Color)

@Composable
private fun accentColors(accent: Accent): AccentColors {
    val scheme = MaterialTheme.colorScheme
    return when (accent) {
        Accent.Primary -> AccentColors(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary)
        Accent.Secondary -> AccentColors(scheme.secondaryContainer, scheme.onSecondaryContainer, scheme.secondary)
        Accent.Tertiary -> AccentColors(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.tertiary)
        Accent.Error -> AccentColors(scheme.errorContainer, scheme.onErrorContainer, scheme.error)
        Accent.Neutral -> AccentColors(scheme.surfaceVariant, scheme.onSurfaceVariant, scheme.onSurfaceVariant)
    }
}

private data class KpiItem(
    val title: String,
    val value: String,
    val icon: ImageVector,
    val accent: Accent,
    val footerLabel: String,
    val route: String,
    val progressPct: Int? = null
)

private data class FinanceKpiItem(
    val title: String,
    val badgeText: String,
    val accent: Accent,
    val amount: String,
    val subtitle: String,
    val actionLabel: String?,
    val route: String
)

private data class ModuleItem(
    val title: String,
    val icon: ImageVector,
    val accent: Accent,
    val route: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    onNavigate: (String) -> Unit,
    viewModel: AdminDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var financeScope by remember { mutableStateOf("total") }

    // KPI lists remembered on the dashboard data, not rebuilt per recomposition.
    val academicKpis = remember(state.dashboard) {
        state.dashboard?.let { buildAcademicKpis(it) } ?: emptyList()
    }
    val financeKpis = remember(state.dashboard, financeScope) {
        state.dashboard?.let { buildFinanceKpis(it, financeScope) } ?: emptyList()
    }

    Scaffold(
        topBar = {
            AdminPanelHeader(
                madrasaName = state.madrasaName,
                madrasaLogoUrl = state.madrasaLogoUrl,
                madrasaAddress = state.madrasaAddress,
                userFullName = state.userFullName,
                userRole = state.userRole,
                unreadCount = state.unreadCount,
                onRefresh = { viewModel.loadDashboard(forceRefresh = true) },
                onNavigate = onNavigate
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Contextual Hero Welcome Banner (Exact PremiumDashboardClient.tsx parity)
            item {
                QawmiHeroCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroMetaChips(state.madrasaName)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.dash_greeting_name, state.userFullName),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dash_realtime_summary),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = QawmiPalette.Brand100
                                )
                                Surface(
                                    color = QawmiPalette.Amber400.copy(alpha = 0.20f),
                                    shape = RoundedCornerShape(percent = 50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFDE68A))
                                        Text(translateRoleToBangla(state.userRole), style = MaterialTheme.typography.labelMedium, color = Color(0xFFFDE68A))
                                    }
                                }
                            }
                        }

                        // 3 Interactive Quick Actions
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNavigate(Routes.ATTENDANCE) },
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = QawmiPalette.Brand800
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.CheckBox, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.dash_take_attendance), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(Routes.HIFZ_KITAB) },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.dash_daily_reading_sabak), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(Routes.FEES) },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.dash_collect_fees), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 2. Universal Search
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        viewModel.search(it)
                    },
                    placeholder = { Text(stringResource(R.string.dash_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            state.searchResults?.let { results ->
                if (results.students.isNotEmpty() || results.teachers.isNotEmpty()) {
                    item {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.dash_search_results), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                results.students.take(3).forEach {
                                    Text(stringResource(R.string.dash_search_student, it.displayName, toBanglaNumber(it.roll_number ?: "-")), style = MaterialTheme.typography.bodyMedium)
                                }
                                results.teachers.take(3).forEach {
                                    Text(stringResource(R.string.dash_search_teacher, it.displayName), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (state.isLoading && state.dashboard == null) {
                item { PortalSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            state.error?.let { err ->
                item {
                    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)) {
                        Text(err, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            state.dashboard?.let { d ->
                // 3. Academic & Attendance Header + Finance Scope Toggle
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.dash_overall_stats), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = financeScope == "total", onClick = { financeScope = "total" }, label = { Text(stringResource(R.string.dash_total)) }, modifier = Modifier.heightIn(min = 48.dp))
                            FilterChip(selected = financeScope == "today", onClick = { financeScope = "today" }, label = { Text(stringResource(R.string.dash_todays)) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                }

                item {
                    ResponsiveGrid(items = academicKpis) { item, mod ->
                        WebStyleKpiCard(item, mod) { onNavigate(item.route) }
                    }
                }

                // 4. Financial Highlight Strip (3 Columns)
                item {
                    ResponsiveGrid(items = financeKpis, maxColumnsTablet = 3) { item, mod ->
                        WebStyleFinanceCard(item, mod) { onNavigate(item.route) }
                    }
                }

                // 5. Charts
                item { AttendanceDonutChart(present = d.today_present, absent = d.today_absent) }
                if (d.monthly_income_expense.isNotEmpty()) {
                    item { MonthlyIncomeExpenseChart(items = d.monthly_income_expense) }
                }
                if (d.exam_pass_rate.isNotEmpty()) {
                    item { ExamPassRateSection(rates = d.exam_pass_rate) }
                }
            }

            // 6. Responsive Quick Modules Grid
            item {
                QawmiSectionHeader(title = stringResource(R.string.dash_all_modules))
            }

            item {
                val modules = listOf(
                    ModuleItem(stringResource(R.string.students), Icons.Default.People, Accent.Primary, Routes.STUDENTS),
                    ModuleItem(stringResource(R.string.attendance), Icons.Default.FactCheck, Accent.Primary, Routes.ATTENDANCE),
                    ModuleItem(stringResource(R.string.hifz_kitab), Icons.Default.MenuBook, Accent.Tertiary, Routes.HIFZ_KITAB),
                    ModuleItem(stringResource(R.string.fees), Icons.Default.Payments, Accent.Secondary, Routes.FEES),
                    ModuleItem(stringResource(R.string.dash_exams_leave), Icons.Default.Assignment, Accent.Tertiary, Routes.EXAMS),
                    ModuleItem(stringResource(R.string.dash_accounts_zakat), Icons.Default.AccountBalance, Accent.Error, Routes.FINANCE),
                    ModuleItem(stringResource(R.string.dash_boarding_library), Icons.Default.AdminPanelSettings, Accent.Neutral, Routes.OPERATIONS),
                    ModuleItem(stringResource(R.string.dash_teachers_staff), Icons.Default.People, Accent.Tertiary, Routes.ADMIN_STAFF),
                    ModuleItem(stringResource(R.string.dash_academic_session), Icons.Default.CalendarMonth, Accent.Primary, Routes.ADMIN_SESSIONS),
                    ModuleItem(stringResource(R.string.dash_fee_structure), Icons.Default.Payments, Accent.Secondary, Routes.ADMIN_FEE_STRUCTURES),
                    ModuleItem(stringResource(R.string.dash_fee_waivers), Icons.Default.Percent, Accent.Error, Routes.ADMIN_FEE_WAIVERS),
                    ModuleItem(stringResource(R.string.dash_assignments), Icons.Default.Assignment, Accent.Tertiary, Routes.TEACHER_ASSIGNMENTS),
                    ModuleItem(stringResource(R.string.dash_syllabus), Icons.Default.MenuBook, Accent.Primary, Routes.TEACHER_SYLLABUS),
                    ModuleItem(stringResource(R.string.dash_marks_entry), Icons.Default.Grading, Accent.Secondary, Routes.TEACHER_MARKS),
                    ModuleItem(stringResource(R.string.dash_noorani_progress), Icons.Default.School, Accent.Primary, Routes.NOORANI_PROGRESS)
                )
                ResponsiveGrid(items = modules) { m, mod ->
                    ActionTile(m.title, m.icon, m.accent, mod) { onNavigate(m.route) }
                }
            }
        }
    }
}

private fun buildAcademicKpis(d: com.qawmierp.apk.core.network.dto.DashboardDto): List<KpiItem> {
    val totalMarked = d.today_present + d.today_absent
    val attendancePct = if (totalMarked > 0) ((d.today_present.toFloat() / totalMarked) * 100).toInt() else 0

    val academicKpis = listOf(
        KpiItem(AppStrings.get(R.string.dash_total_students), AppStrings.get(R.string.dash_person_count, toBanglaNumber(d.students_count)), Icons.Default.School, Accent.Primary, AppStrings.get(R.string.dash_all_students), Routes.STUDENTS),
        KpiItem(AppStrings.get(R.string.dash_teachers_staff), AppStrings.get(R.string.dash_person_count, toBanglaNumber(d.teachers_count)), Icons.Default.People, Accent.Tertiary, AppStrings.get(R.string.dash_teachers_staff), Routes.OPERATIONS),
        KpiItem(AppStrings.get(R.string.dash_active_classes), AppStrings.get(R.string.dash_class_count, toBanglaNumber(d.classes_count)), Icons.Default.MenuBook, Accent.Secondary, AppStrings.get(R.string.dash_classes_and_sabak), Routes.HIFZ_KITAB),
        KpiItem(AppStrings.get(R.string.dash_todays_attendance), AppStrings.get(R.string.dash_person_count, toBanglaNumber(d.today_present)), Icons.Default.HowToReg, Accent.Primary, AppStrings.get(R.string.dash_rate_percent, toBanglaNumber(attendancePct)), Routes.ATTENDANCE, attendancePct)
    )
    return academicKpis
}

private fun buildFinanceKpis(d: com.qawmierp.apk.core.network.dto.DashboardDto, financeScope: String): List<FinanceKpiItem> {
    val activeIncome = if (financeScope == "today") d.today_income else d.total_income
    val activeExpense = if (financeScope == "today") d.today_expense else d.total_expense
    val activeNet = activeIncome - activeExpense
    val savingsRate = if (activeIncome > 0) ((activeNet / activeIncome) * 100).toInt() else 0

    val financeKpis = listOf(
        FinanceKpiItem(
            title = if (financeScope == "today") AppStrings.get(R.string.dash_todays_total_income) else AppStrings.get(R.string.dash_total_income_fund),
            badgeText = AppStrings.get(R.string.dash_income),
            accent = Accent.Primary,
            amount = formatBanglaCurrency(activeIncome),
            subtitle = if (financeScope == "today") AppStrings.get(R.string.dash_todays_fee_donation) else AppStrings.get(R.string.dash_todays_collection, formatBanglaCurrency(d.today_income)),
            actionLabel = AppStrings.get(R.string.dash_history_link),
            route = Routes.FINANCE
        ),
        FinanceKpiItem(
            title = if (financeScope == "today") AppStrings.get(R.string.dash_todays_total_expense) else AppStrings.get(R.string.dash_total_expense_boarding),
            badgeText = AppStrings.get(R.string.dash_expense),
            accent = Accent.Error,
            amount = formatBanglaCurrency(activeExpense),
            subtitle = if (financeScope == "today") AppStrings.get(R.string.dash_todays_general_expense) else AppStrings.get(R.string.dash_total_institutional_expense),
            actionLabel = null,
            route = Routes.FINANCE
        ),
        FinanceKpiItem(
            title = if (financeScope == "today") AppStrings.get(R.string.dash_todays_net_surplus) else AppStrings.get(R.string.dash_net_fund_balance),
            badgeText = if (activeNet >= 0) AppStrings.get(R.string.dash_surplus) else AppStrings.get(R.string.dash_deficit),
            accent = if (activeNet >= 0) Accent.Tertiary else Accent.Secondary,
            amount = formatBanglaCurrency(kotlin.math.abs(activeNet)),
            subtitle = if (activeIncome > 0) AppStrings.get(R.string.dash_income_expense_ratio, toBanglaNumber(savingsRate)) else AppStrings.get(R.string.dash_financial_overview),
            actionLabel = AppStrings.get(R.string.dash_accounting_link),
            route = Routes.FINANCE
        )
    )
    return financeKpis
}

@Composable
private fun WebStyleKpiCard(item: KpiItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = accentColors(item.accent)
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.value,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(item.icon, contentDescription = null, tint = colors.onContainer, modifier = Modifier.size(20.dp))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            if (item.progressPct != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.footerLabel, style = MaterialTheme.typography.labelMedium, color = colors.strong, fontWeight = FontWeight.SemiBold)
                    }
                    LinearProgressIndicator(
                        progress = { (item.progressPct.coerceIn(0, 100)) / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.extraSmall),
                        color = colors.strong,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.footerLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun WebStyleFinanceCard(item: FinanceKpiItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = accentColors(item.accent)
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(color = colors.container, shape = RoundedCornerShape(percent = 50)) {
                    Text(
                        item.badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onContainer
                    )
                }
            }

            Text(
                item.amount,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.strong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                item.actionLabel?.let { lbl ->
                    Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.strong)
                }
            }
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    icon: ImageVector,
    accent: Accent,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColors(accent).container),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accentColors(accent).onContainer, modifier = Modifier.size(17.dp))
            }
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Madrasa/date/time chips with their own minute clock (Batch 27 B4):
 * the 60s tick recomposes only these chips, not the whole dashboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroMetaChips(madrasaName: String) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            now = Date()
        }
    }
    val dateStr = remember(now) { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("bn", "BD")).format(now) }
    val timeStr = remember(now) { SimpleDateFormat("hh:mm a", Locale("bn", "BD")).format(now) }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.15f),
            shape = RoundedCornerShape(percent = 50)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Apartment, contentDescription = null, modifier = Modifier.size(16.dp), tint = QawmiPalette.Brand200)
                Text(madrasaName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
        Surface(
            color = Color.Black.copy(alpha = 0.15f),
            shape = RoundedCornerShape(percent = 50)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = QawmiPalette.Brand200)
                Text(dateStr, style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
        Surface(
            color = Color.Black.copy(alpha = 0.15f),
            shape = RoundedCornerShape(percent = 50)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFCD34D))
                Text(timeStr, style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
    }
}
