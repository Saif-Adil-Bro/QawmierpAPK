package com.qawmierp.apk.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.qawmierp.apk.R
import com.qawmierp.apk.core.network.dto.HifzLogDto
import com.qawmierp.apk.ui.theme.QawmiPalette

/**
 * Madrasa logo with a letter placeholder behind it: while the image
 * loads (or when the madrasa has no logo / it fails) the first letter
 * of the name shows on the template emerald logo gradient (radius 12)
 * instead of an empty box.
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
    Box(
        modifier = Modifier.size(size).clip(shape)
            .background(QawmiPalette.LogoGradient)
            .background(containerColor.copy(alpha = if (containerColor == Color.Unspecified) 0f else 1f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name?.trim()?.firstOrNull()?.toString() ?: "م",
            color = contentColor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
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
    MadrasaLogoImage(
        name = name,
        logoUrl = photoUrl,
        size = size,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor
    )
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
