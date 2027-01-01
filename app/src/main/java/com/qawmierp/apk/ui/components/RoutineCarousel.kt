package com.qawmierp.apk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.toBanglaNumber
import com.qawmierp.apk.core.network.dto.RoutineDto
import com.qawmierp.apk.ui.portal.RoutineClock
import com.qawmierp.apk.ui.portal.RoutineSlotStatus
import com.qawmierp.apk.ui.theme.QawmiDimens
import com.qawmierp.apk.ui.theme.QawmiPalette
import com.qawmierp.apk.ui.theme.isQawmiDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Today's running-routine carousel (template key feature): snap-scrolling
 * cards at 82% width, live class highlighted with a pulsing badge and
 * progress bar, next class amber, finished classes muted; timeline dots
 * underneath and a detail bottom sheet (top radius 26) on tap. Data is
 * the existing portal routine list — nothing is fabricated; fields the
 * server does not send (teacher name on older payloads) are not shown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineCarousel(
    routines: List<RoutineDto>,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (routines.isEmpty()) return

    // Re-evaluate "live" every minute so the highlight moves on its own.
    var nowMinutes by remember { mutableIntStateOf(RoutineClock.nowMinutes()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            nowMinutes = RoutineClock.nowMinutes()
        }
    }

    val focusIndex = remember(routines, nowMinutes) {
        RoutineClock.focusIndex(routines, nowMinutes)
    }
    val pagerState = rememberPagerState(initialPage = focusIndex) { routines.size }
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<RoutineDto?>(null) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        QawmiSectionHeader(
            title = stringResource(R.string.portal_running_routine),
            subtitle = stringResource(R.string.portal_running_routine_hint),
            icon = Icons.Default.Schedule,
            action = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Jump-to-live pill (template "চলমান").
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(QawmiPalette.Brand500.copy(alpha = 0.15f))
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(focusIndex) }
                            }
                            .heightIn(min = QawmiDimens.MinTouchTarget)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(QawmiPalette.Brand500)
                        )
                        Text(
                            text = stringResource(R.string.portal_jump_to_live),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isQawmiDark) QawmiPalette.Brand300 else QawmiPalette.Brand700
                        )
                    }
                    TextButton(
                        onClick = onViewAll,
                        modifier = Modifier.heightIn(min = QawmiDimens.MinTouchTarget)
                    ) {
                        Text(
                            text = stringResource(R.string.portal_view_all),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // Card = 82% of the viewport width, centred (template).
            val sidePadding = maxWidth * 0.09f
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = sidePadding),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                RoutineSlotCard(
                    routine = routines[page],
                    status = RoutineClock.statusAt(routines, page, nowMinutes),
                    nowMinutes = nowMinutes,
                    onClick = { selected = routines[page] }
                )
            }
        }

        // Timeline dots.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            routines.indices.forEach { i ->
                val isCurrent = pagerState.currentPage == i
                val isLive = RoutineClock.statusAt(routines, i, nowMinutes) ==
                    RoutineSlotStatus.Live
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = if (isCurrent) 18.dp else 6.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isLive -> QawmiPalette.Brand500
                                isCurrent -> QawmiPalette.Brand500.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            }
                        )
                )
            }
        }
    }

    selected?.let { routine ->
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            sheetState = rememberModalBottomSheetState(),
            shape = RoundedCornerShape(
                topStart = QawmiDimens.SheetRadius,
                topEnd = QawmiDimens.SheetRadius
            ),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.portal_class_details),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                routine.class_name?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                SheetDetailRow(
                    label = stringResource(R.string.portal_time_label),
                    value = timeRangeText(routine)
                )
                routine.teacher_name?.takeIf { it.isNotBlank() }?.let { teacher ->
                    SheetDetailRow(
                        label = stringResource(
                            R.string.portal_routine_teacher_label
                        ),
                        value = teacher
                    )
                }
                (routine.clean_room ?: routine.room_number)
                    ?.takeIf { it.isNotBlank() }?.let { room ->
                        SheetDetailRow(
                            label = stringResource(R.string.portal_room_label),
                            value = room
                        )
                    }
                routine.display_subtitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun timeRangeText(routine: RoutineDto): String =
    listOfNotNull(
        routine.start_time?.takeIf { it.isNotBlank() },
        routine.end_time?.takeIf { it.isNotBlank() }
    ).joinToString(" – ").let { toBanglaNumber(it) }

@Composable
private fun RoutineSlotCard(
    routine: RoutineDto,
    status: RoutineSlotStatus,
    nowMinutes: Int,
    onClick: () -> Unit
) {
    val dark = isQawmiDark
    val border = when (status) {
        RoutineSlotStatus.Live -> BorderStroke(
            2.dp,
            QawmiPalette.Brand500.copy(alpha = if (dark) 0.70f else 0.80f)
        )
        RoutineSlotStatus.Next -> BorderStroke(
            1.dp,
            QawmiPalette.Amber400.copy(alpha = if (dark) 0.35f else 0.60f)
        )
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val container = when (status) {
        RoutineSlotStatus.Live -> Color.Transparent // gradient below
        RoutineSlotStatus.Past ->
            if (dark) Color(0xFF101826) else Color(0xFFF8FAFC)
        else -> MaterialTheme.colorScheme.surface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(QawmiDimens.CardRadius),
        color = container,
        border = border,
        shadowElevation = if (status == RoutineSlotStatus.Live) 4.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (status == RoutineSlotStatus.Live) {
                        Modifier.background(
                            Brush.linearGradient(
                                if (dark) listOf(Color(0xFF102926), Color(0xFF131F32))
                                else listOf(QawmiPalette.Brand50, Color.White)
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(QawmiDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(status)
                Text(
                    text = timeRangeText(routine),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = routine.title,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val sub = listOfNotNull(
                routine.class_name?.takeIf { it.isNotBlank() },
                routine.display_subtitle?.takeIf { it.isNotBlank() },
                (routine.clean_room ?: routine.room_number)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { stringResource(R.string.portal_room, it) }
            ).joinToString(" • ")
            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            routine.teacher_name?.takeIf { it.isNotBlank() }?.let { teacher ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = teacher,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            RoutineSlotFooter(routine, status, nowMinutes)
        }
    }
}

@Composable
private fun StatusBadge(status: RoutineSlotStatus) {
    when (status) {
        RoutineSlotStatus.Live -> Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(QawmiPalette.Brand500)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LivePulseDot()
            Text(
                text = stringResource(R.string.portal_now_running),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        RoutineSlotStatus.Next -> QawmiBadge(
            text = stringResource(R.string.portal_next_class),
            tint = QawmiTint.Amber
        )
        RoutineSlotStatus.Past -> Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = QawmiPalette.Brand500,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(R.string.portal_completed_class),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RoutineSlotStatus.Upcoming -> QawmiBadge(
            text = stringResource(R.string.portal_upcoming_class),
            tint = QawmiTint.Sky
        )
    }
}

@Composable
private fun RoutineSlotFooter(
    routine: RoutineDto,
    status: RoutineSlotStatus,
    nowMinutes: Int
) {
    when (status) {
        RoutineSlotStatus.Live -> {
            val progress = RoutineClock.progress(routine, nowMinutes)
            val remaining = RoutineClock.minutesUntilBoundary(routine, nowMinutes)
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        R.string.portal_class_running_pct,
                        toBanglaNumber((progress * 100).roundToInt().toString())
                    ),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isQawmiDark) QawmiPalette.Brand300 else QawmiPalette.Brand700
                )
                if (remaining != null) {
                    Text(
                        text = stringResource(
                            R.string.portal_minutes_left,
                            toBanglaNumber(remaining.toString())
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isQawmiDark) Color(0xFFFCD34D) else QawmiPalette.Amber600
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = QawmiPalette.Brand500,
                trackColor = if (isQawmiDark) QawmiPalette.Brand900
                else QawmiPalette.Brand200.copy(alpha = 0.7f)
            )
        }
        RoutineSlotStatus.Next -> {
            val wait = RoutineClock.minutesUntilBoundary(routine, nowMinutes)
            FooterRow(
                left = if (wait != null) {
                    stringResource(
                        R.string.portal_starts_in_minutes,
                        toBanglaNumber(wait.toString())
                    )
                } else {
                    stringResource(R.string.portal_next_class)
                }
            )
        }
        RoutineSlotStatus.Past -> FooterRow(
            left = stringResource(R.string.portal_previous_class)
        )
        RoutineSlotStatus.Upcoming -> FooterRow(
            left = stringResource(R.string.portal_upcoming_class)
        )
    }
}

@Composable
private fun FooterRow(left: String) {
    Spacer(Modifier.height(2.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = left,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.portal_view_details),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
