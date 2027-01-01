package com.qawmierp.apk.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qawmierp.apk.R

/**
 * QawmiERP design tokens (Batch 27C).
 *
 * Brand: deep emerald primary + warm gold secondary on a calm slate-green
 * neutral base. Every Material 3 color role is set explicitly for both
 * light and dark so no screen falls back to the default purple-ish scheme.
 * Screens should read colors from [MaterialTheme.colorScheme], sizes from
 * [QawmiDimens] and corner radii from [MaterialTheme.shapes] instead of
 * hardcoding hex values or one-off dp/sp numbers.
 */

/** Always-dark portal top bar colors; identical in light and dark mode. */
object QawmiBrand {
    /** Portal (teacher / guardian) top bar background. */
    val TopBarContainer = Color(0xFF0F172A)

    /** Slightly raised chip/button surface on the dark top bar. */
    val TopBarContainerVariant = Color(0xFF1E293B)

    /** Primary text/icon color on the dark top bar. */
    val OnTopBar = Color(0xFFF8FAFC)

    /** Muted text/icon color on the dark top bar. */
    val OnTopBarVariant = Color(0xFFCBD5E1)

    /** Emerald accent chip on the dark top bar (e.g. key/settings action). */
    val TopBarAccentContainer = Color(0xFF064E3B)
    val OnTopBarAccentContainer = Color(0xFF6EE7B7)
    val TopBarAccentOutline = Color(0xFF065F46)
}

/** Shared spacing / sizing tokens so every screen breathes the same way. */
object QawmiDimens {
    /** Minimum interactive size (Material accessibility guideline). */
    val MinTouchTarget = 48.dp

    /** Horizontal page padding. */
    val ScreenPadding = 16.dp

    /** Inner padding of a standard card. */
    val CardPadding = 16.dp

    /** Gap between stacked cards / list items. */
    val ItemSpacing = 12.dp

    /** Gap between page sections. */
    val SectionSpacing = 20.dp

    /** Standard top bar height (excluding status bar inset). */
    val TopBarHeight = 64.dp

    /** Corner radius for cards (mirrors shapes.medium). */
    val CardRadius = 16.dp

    /** Corner radius for inputs and buttons (mirrors shapes.small). */
    val InputRadius = 12.dp
}

val SolaimanLipiFontFamily = FontFamily(
    Font(R.font.solaimanlipi, FontWeight.Normal),
    Font(R.font.solaimanlipi, FontWeight.Medium),
    Font(R.font.solaimanlipi_bold, FontWeight.SemiBold),
    Font(R.font.solaimanlipi_bold, FontWeight.Bold)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    inversePrimary = Color(0xFF5EEAD4),
    secondary = Color(0xFFB45309),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = Color(0xFF155E75),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF164E63),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6F8F7),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceTint = Color(0xFF0F766E),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFF8FAFC),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFDDE5E1),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE7ECEA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFDFC),
    surfaceContainer = Color(0xFFF1F5F3),
    surfaceContainerHigh = Color(0xFFEAF0ED),
    surfaceContainerHighest = Color(0xFFE2EAE6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    inversePrimary = Color(0xFF0F766E),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF67E8F9),
    onTertiary = Color(0xFF083344),
    tertiaryContainer = Color(0xFF155E75),
    onTertiaryContainer = Color(0xFFCFFAFE),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111C2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceTint = Color(0xFF2DD4BF),
    inverseSurface = Color(0xFFF1F5F9),
    inverseOnSurface = Color(0xFF0F172A),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFF2A3A4F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF24344C),
    surfaceDim = Color(0xFF0B1220),
    surfaceContainerLowest = Color(0xFF070D18),
    surfaceContainerLow = Color(0xFF0F1A2B),
    surfaceContainer = Color(0xFF16233A),
    surfaceContainerHigh = Color(0xFF1C2C46),
    surfaceContainerHighest = Color(0xFF24344C)
)

/**
 * Full type scale in SolaimanLipi. Body text sits at 14–15sp and no label
 * goes below 12sp; line heights stay generous for Bengali conjuncts.
 */
private val QawmiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 52.sp
    ),
    displayMedium = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 44.sp
    ),
    displaySmall = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 40.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SolaimanLipiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 17.sp
    )
)

/** Card radius 16dp (medium), input/button radius 12dp (small). */
val QawmiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(QawmiDimens.InputRadius),
    medium = RoundedCornerShape(QawmiDimens.CardRadius),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
