package com.qawmierp.apk.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qawmierp.apk.R

/**
 * QawmiERP design tokens — director-approved UI template redesign
 * (2027-01-01, `UI.html` prototype).
 *
 * Brand: emerald scale (#10B981 family) on a calm slate-green neutral
 * base; deep navy surfaces in dark mode. Every Material 3 color role is
 * set explicitly for both light and dark so no screen falls back to the
 * default purple-ish scheme. Screens should read colors from
 * [MaterialTheme.colorScheme], sizes from [QawmiDimens] and corner radii
 * from [MaterialTheme.shapes] instead of hardcoding hex values.
 *
 * Surface role mapping (template):
 * - background            light #F2F6F5 / dark #090F1A
 * - surface (card)        light #FFFFFF / dark #121B2B
 * - surfaceContainerLowest (header / drawer)
 *                         light #FFFFFF / dark #0D1524
 * - surfaceContainer (sheet)   light #FFFFFF / dark #131D30
 * - surfaceContainerHigh (elevated) light #EAF1EE / dark #1A2538
 * - inverseSurface (drawer)    light #FFFFFF / dark #0D1524
 */

/** Emerald brand scale from the template, plus its supporting accents. */
object QawmiPalette {
    val Brand50 = Color(0xFFECFDF5)
    val Brand100 = Color(0xFFD1FAE5)
    val Brand200 = Color(0xFFA7F3D0)
    val Brand300 = Color(0xFF6EE7B7)
    val Brand400 = Color(0xFF34D399)
    val Brand500 = Color(0xFF10B981)
    val Brand600 = Color(0xFF059669)
    val Brand700 = Color(0xFF047857)
    val Brand800 = Color(0xFF065F46)
    val Brand900 = Color(0xFF064E3B)
    val Teal600 = Color(0xFF0D9488)
    val Teal700 = Color(0xFF0F766E)

    val DarkBg = Color(0xFF090F1A)
    val DarkCard = Color(0xFF121B2B)
    val DarkElevated = Color(0xFF1A2538)
    val DarkHeader = Color(0xFF0D1524)
    val DarkSheet = Color(0xFF131D30)
    val LightBg = Color(0xFFF2F6F5)

    val Amber400 = Color(0xFFFBBF24)
    val Amber500 = Color(0xFFF59E0B)
    val Amber600 = Color(0xFFD97706)

    /** Hero gradient: #065F46 → #047857 → #0F766E (template). */
    val HeroGradient: Brush
        get() = Brush.linearGradient(listOf(Brand800, Brand700, Teal700))

    /** Logo tile gradient: emerald-500 → teal-600 (template). */
    val LogoGradient: Brush
        get() = Brush.linearGradient(listOf(Brand500, Teal600))
}

/**
 * Portal top bar colors, resolved from the active scheme so the header
 * follows the template in both modes (white in light, #0D1524 in dark)
 * instead of staying always-dark.
 */
object QawmiBrand {
    /** Portal (teacher / guardian) top bar background. */
    val TopBarContainer: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerLowest

    /** Slightly raised chip/button surface on the top bar. */
    val TopBarContainerVariant: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    /** Primary text/icon color on the top bar. */
    val OnTopBar: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface

    /** Muted text/icon color on the top bar. */
    val OnTopBarVariant: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /** Emerald accent chip on the top bar (e.g. key/settings action). */
    val TopBarAccentContainer: Color
        @Composable get() = MaterialTheme.colorScheme.primaryContainer
    val OnTopBarAccentContainer: Color
        @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
    val TopBarAccentOutline: Color
        @Composable get() = MaterialTheme.colorScheme.outlineVariant
}

/** True when the active scheme is the dark one (template navy surfaces). */
val isQawmiDark: Boolean
    @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Shared spacing / sizing tokens so every screen breathes the same way. */
object QawmiDimens {
    /** Minimum interactive size (Material accessibility guideline). */
    val MinTouchTarget = 48.dp

    /** Horizontal page padding. */
    val ScreenPadding = 16.dp

    /** Inner padding of a standard card (template p-3.5). */
    val CardPadding = 14.dp

    /** Gap between stacked cards / list items. */
    val ItemSpacing = 12.dp

    /** Gap between page sections. */
    val SectionSpacing = 20.dp

    /** Standard top bar height (excluding status bar inset). */
    val TopBarHeight = 56.dp

    /** Corner radius for cards (mirrors shapes.medium). */
    val CardRadius = 16.dp

    /** Corner radius for inputs and buttons (mirrors shapes.small). */
    val InputRadius = 12.dp

    /** Hero card corner radius (template rounded-[22px]). */
    val HeroRadius = 22.dp

    /** Bottom sheet top corner radius (template rounded-t-[26px]). */
    val SheetRadius = 26.dp

    /** Visible header icon-button box (template w-9 h-9 rounded-xl). */
    val HeaderIconButton = 36.dp

    /** Tinted KPI / quick-menu icon tile (template w-8 h-8 rounded-xl). */
    val IconTile = 32.dp
}

/**
 * Hind Siliguri 400/500/600/700, bundled in res/font (template font).
 * Copyright (c) 2015 Indian Type Foundry, SIL Open Font License 1.1 —
 * full license text ships in assets/licenses/hind_siliguri_OFL.txt.
 */
val HindSiliguriFontFamily = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold)
)

private val LightColors = lightColorScheme(
    primary = QawmiPalette.Brand600,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = QawmiPalette.Brand100,
    onPrimaryContainer = QawmiPalette.Brand900,
    inversePrimary = QawmiPalette.Brand400,
    secondary = Color(0xFFB45309),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = QawmiPalette.Teal700,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF134E4A),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = QawmiPalette.LightBg,
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF64748B),
    surfaceTint = QawmiPalette.Brand600,
    inverseSurface = Color(0xFFFFFFFF),
    inverseOnSurface = Color(0xFF0F172A),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE2E8F0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE7ECEA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEAF1EE),
    surfaceContainerHighest = Color(0xFFDDE8E3)
)

private val DarkColors = darkColorScheme(
    primary = QawmiPalette.Brand400,
    onPrimary = QawmiPalette.Brand900,
    primaryContainer = QawmiPalette.Brand800,
    onPrimaryContainer = QawmiPalette.Brand100,
    inversePrimary = QawmiPalette.Brand600,
    secondary = QawmiPalette.Amber400,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = QawmiPalette.DarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = QawmiPalette.DarkCard,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = QawmiPalette.DarkElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceTint = QawmiPalette.Brand400,
    inverseSurface = QawmiPalette.DarkHeader,
    inverseOnSurface = Color(0xFFF1F5F9),
    outline = Color(0xFF475569),
    // Template card border: white at 6% on dark surfaces.
    outlineVariant = Color(0x0FFFFFFF),
    scrim = Color(0xFF000000),
    surfaceBright = QawmiPalette.DarkElevated,
    surfaceDim = QawmiPalette.DarkBg,
    surfaceContainerLowest = QawmiPalette.DarkHeader,
    surfaceContainerLow = QawmiPalette.DarkCard,
    surfaceContainer = QawmiPalette.DarkSheet,
    surfaceContainerHigh = QawmiPalette.DarkElevated,
    surfaceContainerHighest = Color(0xFF22314A)
)

/**
 * Full type scale in Hind Siliguri. Header/section titles sit at
 * 14–15sp (template), body at 14–15sp; line heights stay generous
 * for Bengali conjuncts.
 */
private val QawmiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 52.sp
    ),
    displayMedium = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 44.sp
    ),
    displaySmall = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 40.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelSmall = TextStyle(
        fontFamily = HindSiliguriFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp
    )
)

/**
 * Card radius 16dp (medium), input/button radius 12dp (small),
 * hero radius 22dp (large), sheet radius 26dp (extraLarge).
 */
val QawmiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(QawmiDimens.InputRadius),
    medium = RoundedCornerShape(QawmiDimens.CardRadius),
    large = RoundedCornerShape(QawmiDimens.HeroRadius),
    extraLarge = RoundedCornerShape(QawmiDimens.SheetRadius)
)

@Composable
fun QawmiErpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = QawmiTypography,
        shapes = QawmiShapes,
        content = content
    )
}
