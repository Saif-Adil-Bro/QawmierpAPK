package com.qawmierp.apk.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.qawmierp.apk.R
import com.qawmierp.apk.core.network.dto.HifzLogDto
import com.qawmierp.apk.ui.theme.QawmiPalette

/**
 * Madrasa logo: the real logo image when the server sends one; while it
 * loads, when there is no logo, or when loading fails, a mosque icon on
 * the template emerald logo gradient (radius 12) shows instead. No
 * initial-letter badge anywhere (director, 2027-01-02).
 */
@Composable
fun MadrasaLogoImage(
    name: String?,
    logoUrl: String?,
    size: Dp = 40.dp,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.White
) {
    var loadFailed by remember(logoUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier.size(size).clip(shape)
            .background(QawmiPalette.LogoGradient)
            .background(containerColor.copy(alpha = if (containerColor == Color.Unspecified) 0f else 1f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Mosque,
            contentDescription = name,
            tint = contentColor,
            modifier = Modifier.size(size * 0.55f)
        )
        if (!logoUrl.isNullOrBlank() && !loadFailed) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Student/teacher photo with an initial-letter fallback. */
@Composable
fun PersonAvatar(
    name: String?,
    photoUrl: String?,
    size: Dp = 52.dp,
    shape: Shape = CircleShape,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.White
) {
    var loadFailed by remember(photoUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier.size(size).clip(shape)
            .background(QawmiPalette.LogoGradient)
            .background(containerColor.copy(alpha = if (containerColor == Color.Unspecified) 0f else 1f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name?.trim()?.firstOrNull()?.toString() ?: "?",
            color = contentColor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (!photoUrl.isNullOrBlank() && !loadFailed) {
            AsyncImage(
                model = photoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Madrasa name that scrolls marquee-style only when it is too long for
 * the available width; a short name stays still (basicMarquee does not
 * animate content that fits).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MarqueeMadrasaName(
    name: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = name,
        style = style,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        modifier = modifier.basicMarquee(
            iterations = Int.MAX_VALUE,
            initialDelayMillis = 1200,
            repeatDelayMillis = 1600
        )
    )
}

/**
 * Shared madrasa identity block for drawers and top bars (guardian,
 * teacher, admin): logo (or mosque icon) + marquee name + small address
 * line. Without an address the [fallbackSubtitle] (portal label /
 * student or teacher line) shows instead; without a name the
 * [fallbackTitle] shows so the bar is never blank while loading.
 */
@Composable
fun MadrasaIdentityBlock(
    madrasaName: String?,
    madrasaAddress: String?,
    madrasaLogoUrl: String?,
    fallbackTitle: String,
    fallbackSubtitle: String? = null,
    logoSize: Dp = 36.dp,
    nameColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MadrasaLogoImage(
            name = madrasaName,
            logoUrl = madrasaLogoUrl,
            size = logoSize
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            MarqueeMadrasaName(
                name = madrasaName?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                style = MaterialTheme.typography.titleSmall,
                color = nameColor,
                modifier = Modifier.fillMaxWidth()
            )
            val subtitle = madrasaAddress?.takeIf { it.isNotBlank() }
                ?: fallbackSubtitle?.takeIf { it.isNotBlank() }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Real sabak from a hifz log row: free text when the teacher wrote it,
 * otherwise para/page from the numeric columns (the row has no
 * sabak/sabqi/manzil text columns — reading those showed "-").
 */
@Composable
fun hifzSabakText(log: HifzLogDto): String {
    log.sabakText?.let { return it }
    val parts = listOfNotNull(
        log.sabak_para?.takeIf { it.isNotBlank() }
            ?.let { stringResource(R.string.misc_para_value, it) },
        log.sabak_page?.takeIf { it.isNotBlank() }
            ?.let { stringResource(R.string.misc_page_value, it) }
    )
    return parts.joinToString(", ").ifBlank { "-" }
}

@Composable
fun hifzSabqiText(log: HifzLogDto): String =
    log.sabqiText
        ?: log.saboki_para?.takeIf { it.isNotBlank() }
            ?.let { stringResource(R.string.misc_para_value, it) }
        ?: "-"

@Composable
fun hifzManzilText(log: HifzLogDto): String =
    log.manzilText
        ?: log.amukhta_para?.takeIf { it.isNotBlank() }
            ?.let { stringResource(R.string.misc_para_value, it) }
        ?: "-"
