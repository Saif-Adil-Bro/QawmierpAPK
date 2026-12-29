package com.qawmierp.apk.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qawmierp.apk.ui.theme.QawmiDimens

/**
 * Batch 27 B3: layout-shaped skeleton placeholders for the main screens
 * (portal, dashboard, lists) instead of a blank page + spinner. Shown
 * only while there is no data yet; background refreshes keep the thin
 * progress bar so existing content never flashes away.
 */

@Composable
private fun shimmerAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    return alpha
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    cornerRadius: Dp = 8.dp
) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha()))
    )
}

/** Hero block + KPI/card rows, shaped like the portal and dashboard. */
@Composable
fun PortalSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(QawmiDimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(QawmiDimens.ItemSpacing)
    ) {
        SkeletonBox(Modifier.fillMaxWidth(), height = 96.dp, cornerRadius = 20.dp)
        repeat(3) {
            SkeletonBox(Modifier.fillMaxWidth(), height = 92.dp, cornerRadius = QawmiDimens.CardRadius)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(QawmiDimens.ItemSpacing)) {
            SkeletonBox(Modifier.weight(1f), height = 84.dp, cornerRadius = QawmiDimens.CardRadius)
            SkeletonBox(Modifier.weight(1f), height = 84.dp, cornerRadius = QawmiDimens.CardRadius)
        }
    }
}

/** Avatar + two text lines per row, shaped like the main lists. */
@Composable
fun ListSkeleton(modifier: Modifier = Modifier, rows: Int = 6) {
    Column(
        modifier.fillMaxWidth().padding(QawmiDimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(QawmiDimens.ItemSpacing)
    ) {
        repeat(rows) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha())
                        )
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(Modifier.fillMaxWidth(0.65f), height = 14.dp)
                    SkeletonBox(Modifier.fillMaxWidth(0.4f), height = 12.dp)
                }
            }
        }
    }
}
