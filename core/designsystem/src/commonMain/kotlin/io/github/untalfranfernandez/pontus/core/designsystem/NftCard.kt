package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val Hairline = 1.dp

/** No price footer: the domain Nft carries none (D6). Width comes from the caller (a grid cell). */
@Composable
fun NftCard(
    name: String,
    collection: String,
    imageUrl: String?,
    chainId: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val maxLines = if (isLargeFont()) Int.MAX_VALUE else 1
    Surface(
        modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(PontusRadius.card),
        color = colors.surface,
        contentColor = colors.onSurface,
        border = BorderStroke(Hairline, colors.outlineVariant),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                PontusImage(imageUrl, Modifier.fillMaxSize())
                ChainBadge(chainId, null, Modifier.align(Alignment.TopStart).padding(PontusSpacing.s))
            }
            Column(Modifier.padding(PontusSpacing.m)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    collection,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
