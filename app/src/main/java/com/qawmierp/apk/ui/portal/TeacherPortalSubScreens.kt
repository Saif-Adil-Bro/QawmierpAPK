package com.qawmierp.apk.ui.portal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.toBanglaNumber
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.Phase2ApiService
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.TeacherExamRoutineDto
import com.qawmierp.apk.core.network.dto.TeacherMarksSummaryDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.ui.components.HeroAmberPill
import com.qawmierp.apk.ui.components.HeroChip
import com.qawmierp.apk.ui.components.ListSkeleton
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiHeaderIconButton
import com.qawmierp.apk.ui.components.QawmiHeroCard
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.QawmiTopBar
import com.qawmierp.apk.ui.theme.QawmiPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

private fun fmtScore(value: Double): String {
    val raw = if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format(Locale.US, "%.1f", value)
    return toBanglaNumber(raw)
}

// ------------------------------------------------------------------ Notices

/**
 * Dedicated teacher notice board (separate from system notifications):
 * class filter chips, `class_name` badges, full notice content, refresh.
 */
@Composable
fun TeacherNoticesScreen(
    onBack: () -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.teacherState.collectAsStateWithLifecycle()
    var selectedClass by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadTeacherPortal() }

    val notices = state.data?.notices.orEmpty()
    val classFilters = remember(notices) {
        notices.mapNotNull { it.class_name?.trim()?.takeIf { c -> c.isNotBlank() } }.distinct().sorted()
    }
    val hasGeneral = remember(notices) {
        notices.any { it.class_name.isNullOrBlank() }
    }
    val filtered = remember(notices, selectedClass) {
        when (selectedClass) {
            null -> notices
            GENERAL_FILTER -> notices.filter { it.class_name.isNullOrBlank() }
            else -> notices.filter { it.class_name?.trim() == selectedClass }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.dash_notice_board),
                subtitle = stringResource(R.string.teacher_notices_count, toBanglaNumber(filtered.size)),
                onBack = onBack,
                actions = {
                    QawmiHeaderIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.portal_refresh),
                        onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOfflineCache) {
                item { OfflineCacheChip() }
            }
            if (state.isLoading && notices.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary) }
            }
            state.error?.let { err ->
                item {
                    QawmiCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        QawmiPrimaryButton(
                            text = stringResource(R.string.portal_retry),
                            onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }
                        )
                    }
                }
            }

            if (classFilters.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedClass == null,
                                onClick = { selectedClass = null },
                                label = { Text(stringResource(R.string.misc_all_jamaats)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        if (hasGeneral) {
                            item {
                                FilterChip(
                                    selected = selectedClass == GENERAL_FILTER,
                                    onClick = { selectedClass = GENERAL_FILTER },
                                    label = { Text(stringResource(R.string.teacher_notice_general)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        items(classFilters) { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (!state.isLoading && state.error == null && filtered.isEmpty()) {
                item {
                    QawmiCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QawmiIconTile(Icons.Default.Campaign, QawmiTint.Amber)
                            Text(
                                stringResource(R.string.teacher_notices_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id.ifBlank { "${it.title}_${it.created_at}" } }) { notice ->
                QawmiCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QawmiIconTile(Icons.Default.Campaign, QawmiTint.Amber)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    notice.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                notice.created_at?.take(10)?.takeIf { it.isNotBlank() }?.let { date ->
                                    Text(
                                        toBanglaNumber(date),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        QawmiBadge(
                            text = notice.class_name?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.teacher_notice_general),
                            tint = if (notice.class_name.isNullOrBlank()) QawmiTint.Sky else QawmiTint.Emerald
                        )
                    }
                    notice.content?.takeIf { it.isNotBlank() }?.let { body ->
                        Text(
                            body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private const val GENERAL_FILTER = "__general__"

// ------------------------------------------------------------ Marks Summary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherMarksSummaryScreen(
    onBack: () -> Unit,
    onOpenMarksEntry: () -> Unit,
    viewModel: PortalViewModel = hiltViewModel()
) {
    val state by viewModel.teacherState.collectAsStateWithLifecycle()
    var selectedExamId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadTeacherPortal() }

    val summaries = state.data?.resolvedMarksSummary.orEmpty()
    val exams = remember(summaries) {
        summaries
            .filter { it.exam_id.isNotBlank() }
            .distinctBy { it.exam_id }
            .map { it.exam_id to (it.exam_name?.takeIf { n -> n.isNotBlank() } ?: it.exam_id) }
    }
    val filtered = remember(summaries, selectedExamId) {
        if (selectedExamId == null) summaries
        else summaries.filter { it.exam_id == selectedExamId }
    }

    val totalStudents = filtered.sumOf { it.total_students.coerceAtLeast(0) }
    val totalEntered = filtered.sumOf { it.entered_count.coerceAtLeast(0) }
    val totalPending = filtered.sumOf { it.pending_count.coerceAtLeast(0) }
    val overallPct = if (totalStudents > 0) ((totalEntered * 100.0) / totalStudents).roundToInt() else 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.teacher_marks_summary),
                subtitle = stringResource(
                    R.string.teacher_marks_summary_sheets_count,
                    toBanglaNumber(filtered.size)
                ),
                onBack = onBack,
                actions = {
                    QawmiHeaderIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.portal_refresh),
                        onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isOfflineCache) {
                item { OfflineCacheChip() }
            }
            if (state.isLoading && summaries.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary) }
            }
            state.error?.let { err ->
                item {
                    QawmiCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        QawmiPrimaryButton(
                            text = stringResource(R.string.portal_retry),
                            onClick = { viewModel.loadTeacherPortal(forceRefresh = true) }
                        )
                    }
                }
            }

            // Hero overview card
            if (summaries.isNotEmpty()) {
                item {
                    QawmiHeroCard {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroAmberPill(stringResource(R.string.teacher_marks_summary_progress))
                            Text(
                                "${toBanglaNumber(overallPct)}%",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (overallPct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                            color = QawmiPalette.Amber400,
                            trackColor = Color.White.copy(alpha = 0.22f)
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HeroChip(
                                stringResource(R.string.teacher_marks_entered_chip, toBanglaNumber(totalEntered))
                            )
                            HeroChip(
                                stringResource(R.string.teacher_marks_pending_chip, toBanglaNumber(totalPending))
                            )
                            HeroChip(
                                stringResource(R.string.teacher_marks_sheets_chip, toBanglaNumber(filtered.size))
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onOpenMarksEntry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = QawmiPalette.Brand800
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.dash_marks_entry),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (exams.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedExamId == null,
                                onClick = { selectedExamId = null },
                                label = { Text(stringResource(R.string.teacher_all_exams)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(exams, key = { it.first }) { (id, name) ->
                            FilterChip(
                                selected = selectedExamId == id,
                                onClick = { selectedExamId = id },
                                label = { Text(name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (!state.isLoading && state.error == null && filtered.isEmpty()) {
                item {
                    QawmiCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QawmiIconTile(Icons.Default.Assessment, QawmiTint.Orange)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.teacher_marks_summary_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        QawmiPrimaryButton(
                            text = stringResource(R.string.dash_marks_entry),
                            onClick = onOpenMarksEntry
                        )
                    }
                }
            }

            items(
                filtered,
                key = { "${it.exam_id}_${it.class_id}_${it.subject_name}" }
            ) { row ->
                MarksSummaryCard(row = row, onOpenMarksEntry = onOpenMarksEntry)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarksSummaryCard(
    row: TeacherMarksSummaryDto,
    onOpenMarksEntry: () -> Unit
) {
    val progress = if (row.total_students > 0) {
        (row.entered_count.toFloat() / row.total_students.toFloat()).coerceIn(0f, 1f)
    } else 0f

    QawmiCard {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    row.subject_name.ifBlank { "-" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val sub = listOfNotNull(
                    row.exam_name?.takeIf { it.isNotBlank() },
                    row.class_name?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (sub.isNotBlank()) {
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (row.is_locked) {
                    QawmiBadge(stringResource(R.string.teacher_exam_locked), tint = QawmiTint.Rose)
                }
                QawmiBadge(
                    text = stringResource(
                        if (row.is_published) R.string.teacher_exam_published
                        else R.string.teacher_exam_draft
                    ),
                    tint = if (row.is_published) QawmiTint.Emerald else QawmiTint.Amber
                )
            }
        }

        // Progress bar
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(
                        R.string.teacher_marks_entered_of_total,
                        toBanglaNumber(row.entered_count),
                        toBanglaNumber(row.total_students)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (row.pending_count > 0) {
                    Text(
                        stringResource(R.string.teacher_marks_pending_count, toBanglaNumber(row.pending_count)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = QawmiTint.Orange.content
                    )
                } else {
                    Text(
                        stringResource(R.string.p2_status_completed),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = QawmiTint.Emerald.content
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                color = if (row.pending_count == 0) QawmiPalette.Brand500 else QawmiPalette.Amber500,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        // Score statistics strip
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatChip(stringResource(R.string.p2_total_marks), fmtScore(row.total_marks))
            row.average_marks?.let {
                StatChip(stringResource(R.string.teacher_marks_avg), fmtScore(it))
            }
            row.highest_marks?.let {
                StatChip(stringResource(R.string.teacher_marks_high), fmtScore(it))
            }
            row.lowest_marks?.let {
                StatChip(stringResource(R.string.teacher_marks_low), fmtScore(it))
            }
            row.pass_count?.let {
                StatChip(stringResource(R.string.teacher_marks_passed), toBanglaNumber(it))
            }
        }

        if (!row.is_locked) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onOpenMarksEntry,
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.dash_marks_entry),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$label:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ------------------------------------------------------------- Exam Routine

/** Pure chronological sorting + deduplication for teacher exam routines. */
object TeacherExamRoutineSorter {
    fun sortAndDedupe(rows: List<TeacherExamRoutineDto>): List<TeacherExamRoutineDto> {
        val unique = LinkedHashMap<String, TeacherExamRoutineDto>()
        for (row in rows) {
            val key = row.id.takeIf { it.isNotBlank() }
                ?: "${row.exam_id}_${row.class_id}_${row.subject_name}_${row.exam_date}_${row.start_time}"
            if (key !in unique) unique[key] = row
        }
        return unique.values.sortedWith(
            compareBy<TeacherExamRoutineDto>(
                { it.exam_date?.take(10)?.takeIf { d -> d.isNotBlank() } ?: "9999-99-99" },
                { RoutineClock.parseMinutes(it.start_time) ?: Int.MAX_VALUE },
                { RoutineClock.parseMinutes(it.end_time) ?: Int.MAX_VALUE },
                { it.start_time?.trim().orEmpty() },
                { it.id }
            )
        )
    }
}

data class TeacherExamRoutineUiState(
    val isLoading: Boolean = false,
    val routines: List<TeacherExamRoutineDto> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class TeacherExamRoutineViewModel @Inject constructor(
    private val phase2Api: Phase2ApiService,
    private val portalApi: QawmiApiService,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(TeacherExamRoutineUiState())
    val state: StateFlow<TeacherExamRoutineUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val endpointRes = safeApiCall(json) { phase2Api.getExamRoutines(limit = 100) }
            val endpointRows = (endpointRes as? ApiResult.Success)?.data
                ?.map { it.toTeacherExamRoutine() }
                .orEmpty()

            if (endpointRes is ApiResult.Success && endpointRows.isNotEmpty()) {
                _state.value = TeacherExamRoutineUiState(
                    isLoading = false,
                    routines = TeacherExamRoutineSorter.sortAndDedupe(endpointRows),
                    error = null
                )
                return@launch
            }

            // Fallback / merge with portal snapshot exam_routines (works on older servers too).
            val portalRes = safeApiCall(json) { portalApi.getTeacherPortal() }
            val portalRows = (portalRes as? ApiResult.Success)?.data?.exam_routines.orEmpty()
            val merged = TeacherExamRoutineSorter.sortAndDedupe(endpointRows + portalRows)

            val err = when {
                merged.isNotEmpty() -> null
                endpointRes is ApiResult.Success || portalRes is ApiResult.Success -> null
                endpointRes is ApiResult.Error -> endpointRes.message
                portalRes is ApiResult.Error -> portalRes.message
                else -> null
            }
            _state.value = TeacherExamRoutineUiState(
                isLoading = false,
                routines = merged,
                error = err
            )
        }
    }
}

@Composable
fun TeacherExamRoutineScreen(
    onBack: () -> Unit,
    viewModel: TeacherExamRoutineViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedExam by remember { mutableStateOf<String?>(null) }
    var selectedClass by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }

    val exams = remember(state.routines) {
        state.routines.mapNotNull { it.exam_name?.trim()?.takeIf { n -> n.isNotBlank() } }.distinct().sorted()
    }
    val classes = remember(state.routines) {
        state.routines.mapNotNull { it.class_name?.trim()?.takeIf { n -> n.isNotBlank() } }.distinct().sorted()
    }
    val filtered = remember(state.routines, selectedExam, selectedClass) {
        state.routines.filter { row ->
            (selectedExam == null || row.exam_name?.trim() == selectedExam) &&
                (selectedClass == null || row.class_name?.trim() == selectedClass)
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { it.exam_date?.take(10)?.takeIf { d -> d.isNotBlank() } ?: "" }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.teacher_exam_routine),
                subtitle = stringResource(
                    R.string.teacher_exam_routine_count,
                    toBanglaNumber(filtered.size)
                ),
                onBack = onBack,
                actions = {
                    QawmiHeaderIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.portal_refresh),
                        onClick = { viewModel.load() }
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading && state.routines.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary) }
            }
            state.error?.let { err ->
                item {
                    QawmiCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        QawmiPrimaryButton(
                            text = stringResource(R.string.portal_retry),
                            onClick = { viewModel.load() }
                        )
                    }
                }
            }

            if (exams.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedExam == null,
                                onClick = { selectedExam = null },
                                label = { Text(stringResource(R.string.teacher_all_exams)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(exams) { exam ->
                            FilterChip(
                                selected = selectedExam == exam,
                                onClick = { selectedExam = exam },
                                label = { Text(exam) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (classes.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedClass == null,
                                onClick = { selectedClass = null },
                                label = { Text(stringResource(R.string.misc_all_jamaats)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(classes) { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (!state.isLoading && state.error == null && filtered.isEmpty()) {
                item {
                    QawmiCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QawmiIconTile(Icons.Default.EventNote, QawmiTint.Indigo)
                            Text(
                                stringResource(R.string.teacher_exam_routine_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            grouped.forEach { (date, rows) ->
                val isToday = date == today
                item(key = "header_$date") {
                    QawmiSectionHeader(
                        title = if (date.isBlank()) stringResource(R.string.teacher_exam_date_tbd)
                        else toBanglaNumber(date),
                        icon = Icons.Default.CalendarToday,
                        iconTint = if (isToday) QawmiTint.Emerald else QawmiTint.Indigo,
                        action = if (isToday) {
                            { QawmiBadge(stringResource(R.string.portal_today), tint = QawmiTint.Emerald) }
                        } else null
                    )
                }
                items(
                    rows,
                    key = { it.id.ifBlank { "${it.exam_date}_${it.subject_name}_${it.start_time}" } }
                ) { row ->
                    QawmiCard {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    row.subject_name?.takeIf { it.isNotBlank() } ?: "-",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                row.exam_name?.takeIf { it.isNotBlank() }?.let { exam ->
                                    Text(
                                        exam,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            row.class_name?.takeIf { it.isNotBlank() }?.let { cls ->
                                Spacer(Modifier.width(8.dp))
                                QawmiBadge(cls, tint = QawmiTint.Indigo)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val timeText = listOfNotNull(
                                row.start_time?.takeIf { it.isNotBlank() },
                                row.end_time?.takeIf { it.isNotBlank() }
                            ).joinToString(" – ")
                            if (timeText.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        toBanglaNumber(timeText),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            row.room_number?.takeIf { it.isNotBlank() }?.let { room ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MeetingRoom,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        stringResource(R.string.portal_room, toBanglaNumber(room)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineCacheChip() {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(12.dp)
    ) {
        Text(
            stringResource(R.string.dash_offline_cache),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
