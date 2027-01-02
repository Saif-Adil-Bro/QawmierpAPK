package com.qawmierp.apk.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qawmierp.apk.ui.theme.QawmiDimens
import com.qawmierp.apk.ui.theme.QawmiPalette
import com.qawmierp.apk.ui.theme.isQawmiDark

/**
 * Shared building blocks of the template design system (2027-01-01):
 * header, card, badge, tinted icon tile, hero, drawer item and buttons
 * so every screen (guardian / teacher / admin) reads as one app.
 */

/**
 * Guarantees at least a 48dp interactive area (Material guideline) while
 * the visible content inside may stay smaller (template 36dp buttons).
 */
fun Modifier.qawmiMinTouchTarget(minSize: Dp = QawmiDimens.MinTouchTarget): Modifier =
    this.sizeIn(minWidth = minSize, minHeight = minSize)

/** Harmonious category tints for KPI / quick-menu icon tiles (template). */
enum class QawmiTint {
    Emerald, Teal, Amber, Sky, Indigo, Violet, Rose, Cyan, Orange;

    /** Icon / label color, readable on both light and dark cards. */
    val content: Color
        @Composable get() = if (isQawmiDark) when (this) {
            Emerald -> QawmiPalette.Brand400
            Teal -> Color(0xFF2DD4BF)
            Amber -> QawmiPalette.Amber400
            Sky -> Color(0xFF38BDF8)
            Indigo -> Color(0xFF818CF8)
            Violet -> Color(0xFFA78BFA)
            Rose -> Color(0xFFFB7185)
            Cyan -> Color(0xFF22D3EE)
            Orange -> Color(0xFFFB923C)
        } else when (this) {
            Emerald -> QawmiPalette.Brand600
            Teal -> QawmiPalette.Teal600
            Amber -> QawmiPalette.Amber600
            Sky -> Color(0xFF0284C7)
            Indigo -> Color(0xFF4F46E5)
            Violet -> Color(0xFF7C3AED)
            Rose -> Color(0xFFE11D48)
            Cyan -> Color(0xFF0891B2)
            Orange -> Color(0xFFEA580C)
        }

    /** Tile / badge background: the tint at 12% (amber 15%, template). */
    val container: Color
        @Composable get() = content.copy(alpha = if (this == Amber) 0.15f else 0.12f)
}

/**
 * Standard content card: 16dp radius, card surface, hairline border
 * (slate-200 light / white 6% dark), soft shadow, 14dp padding.
 * Pass [onClick] only when the whole card is tappable.
 */
@Composable
fun QawmiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentPadding: PaddingValues = PaddingValues(QawmiDimens.CardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = CardDefaults.cardColors(
        containerColor = containerColor,
        contentColor = contentColor
    )
    val border = BorderStroke(1.dp, borderColor)
    val elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    val shape = MaterialTheme.shapes.medium

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
    }
}

/** Tinted icon tile: 32dp, radius 12 (template KPI / quick menu). */
@Composable
fun QawmiIconTile(
    icon: ImageVector,
    tint: QawmiTint = QawmiTint.Emerald,
    modifier: Modifier = Modifier,
    size: Dp = QawmiDimens.IconTile,
    iconSize: Dp = 16.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.content,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Small pill badge in a category tint (template status pills). */
@Composable
fun QawmiBadge(
    text: String,
    modifier: Modifier = Modifier,
    tint: QawmiTint = QawmiTint.Emerald
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = tint.content,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(tint.container)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/**
 * Header icon button: visible 36dp box, radius 12, slate-100 / white-6%
 * background (template), inside a 48dp touch target. [badgeCount] > 0
 * shows the real unread count pill (capped at 99+).
 */
@Composable
fun QawmiHeaderIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Box(
        modifier = modifier
            .qawmiMinTouchTarget()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(QawmiDimens.HeaderIconButton)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isQawmiDark) Color.White.copy(alpha = 0.06f)
                    else Color(0xFFF1F5F9)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }
        if (badgeCount > 0) {
            val label = if (badgeCount > 99) "99+" else badgeCount.toString()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .sizeIn(minWidth = 17.dp, minHeight = 17.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.onError,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Standard page top bar (template header): header surface, optional
 * 36dp back button, title 14sp bold with 11sp emerald subtitle,
 * trailing [actions], hairline divider underneath.
 */
@Composable
fun QawmiTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = QawmiDimens.TopBarHeight)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    QawmiHeaderIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backContentDescription,
                        onClick = onBack
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isQawmiDark) QawmiPalette.Brand400 else QawmiPalette.Brand600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                actions()
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Section heading row (template): optional tinted icon tile, title
 * 14.5sp bold with 11sp muted subtitle, optional trailing [action].
 */
@Composable
fun QawmiSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: QawmiTint = QawmiTint.Emerald,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            QawmiIconTile(icon = icon, tint = iconTint, size = 24.dp, iconSize = 14.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (action != null) {
            action()
        }
    }
}

/**
 * Islamic diamond pattern (template hero-pattern SVG): white strokes at
 * 9% opacity, 60dp tile of interlocking diamonds. Drawn behind hero
 * content; purely decorative.
 */
@Composable
fun IslamicDiamondPattern(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tile = 60.dp.toPx()
        val r = 15.dp.toPx()
        val stroke = Stroke(width = 1.dp.toPx())
        val color = Color.White.copy(alpha = 0.09f)
        var ty = -tile
        while (ty < size.height + tile) {
            var tx = -tile
            while (tx < size.width + tile) {
                // Diamond centers of the template tile.
                val centers = listOf(
                    Offset(tx + tile / 2, ty + r),
                    Offset(tx + tile / 2, ty + tile - r),
                    Offset(tx, ty + tile / 2),
                    Offset(tx + tile, ty + tile / 2)
                )
                centers.forEach { c ->
                    val path = Path().apply {
                        moveTo(c.x, c.y - r)
                        lineTo(c.x + r, c.y)
                        lineTo(c.x, c.y + r)
                        lineTo(c.x - r, c.y)
                        close()
                    }
                    drawPath(path, color, style = stroke)
                }
                tx += tile
            }
            ty += tile
        }
    }
}

/**
 * Hero card (template): emerald gradient #065F46→#047857→#0F766E,
 * radius 22, diamond pattern and soft ambient glows, white content.
 */
@Composable
fun QawmiHeroCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(QawmiDimens.HeroRadius))
            .background(QawmiPalette.HeroGradient)
    ) {
        IslamicDiamondPattern(Modifier.matchParentSize())
        // Soft ambient glows (template blurred circles, approximated).
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = QawmiPalette.Brand200.copy(alpha = 0.16f),
                radius = 72.dp.toPx(),
                center = Offset(size.width - 8.dp.toPx(), (-16).dp.toPx())
            )
            drawCircle(
                color = QawmiPalette.Amber400.copy(alpha = 0.12f),
                radius = 64.dp.toPx(),
                center = Offset(16.dp.toPx(), size.height + 12.dp.toPx())
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(contentPadding),
            content = content
        )
    }
}

/** Black-15% info chip on the hero (template roll / jamaat / id chips). */
@Composable
fun HeroChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/** Amber status pill on the hero (template "নিয়মিত শিক্ষার্থী"). */
@Composable
fun HeroAmberPill(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(QawmiPalette.Amber400.copy(alpha = 0.20f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(Color(0xFFFCD34D))
        )
        Text(
            text = text,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFFDE68A),
            maxLines = 1
        )
    }
}

/** Mini attendance progress ring (template KPI 36dp SVG ring). */
@Composable
fun AttendanceRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = 3.5.dp.toPx()
        val inset = strokeWidth / 2
        val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
        drawArc(
            color = track,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )
        drawArc(
            color = QawmiPalette.Brand500,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

/** Pulsing live dot (template livePulse animation). */
@Composable
fun LivePulseDot(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    dotSize: Dp = 8.dp
) {
    val transition = rememberInfiniteTransition(label = "livePulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Restart
        ),
        label = "livePulseScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Restart
        ),
        label = "livePulseAlpha"
    )
    Box(modifier = modifier.size(dotSize), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .scale(scale)
                .clip(CircleShape)
                .background(color.copy(alpha = alpha))
        )
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Drawer row (template): radius 12, active = emerald tint with emerald
 * label, optional unread badge pill. Drawer surface itself comes from
 * the theme (white light / #0D1524 dark).
 */
@Composable
fun QawmiDrawerItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val contentColor = if (active) {
        if (isQawmiDark) QawmiPalette.Brand300 else QawmiPalette.Brand700
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) QawmiPalette.Brand500.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .heightIn(min = QawmiDimens.MinTouchTarget)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = contentColor)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = if (active) contentColor else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (badgeCount > 0) {
            Text(
                text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                color = MaterialTheme.colorScheme.onError,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        } else if (active) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(QawmiPalette.Brand500)
            )
        }
    }
}

/** Primary action button: emerald-600, white label, radius 12. */
@Composable
fun QawmiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = QawmiPalette.Brand600,
            contentColor = Color.White
        ),
        modifier = modifier.heightIn(min = QawmiDimens.MinTouchTarget)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

/** Secondary action button: hairline outline, emerald label, radius 12. */
@Composable
fun QawmiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (isQawmiDark) QawmiPalette.Brand400 else QawmiPalette.Brand700
        ),
        modifier = modifier.heightIn(min = QawmiDimens.MinTouchTarget)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}
