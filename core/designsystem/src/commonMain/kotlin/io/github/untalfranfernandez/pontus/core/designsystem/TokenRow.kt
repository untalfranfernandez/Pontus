package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val IconSize = 40.dp
private val BadgeOffset = 2.dp

/** No change-% slot: the domain Token carries none (D6). [fiat] null drops the value, it is not replaced by a dash. */
@Suppress("LongParameterList") // flat like NftCard: a wrapper class for the icon would defeat Compose skipping
@Composable
fun TokenRow(
    name: String,
    amount: String,
    fiat: String?,
    imageUrl: String?,
    chainId: String,
    modifier: Modifier = Modifier,
) {
    val large = isLargeFont()
    val mono = pontusMonoFontFamily()
    val maxLines = if (large) Int.MAX_VALUE else 1
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .semantics(mergeDescendants = true) {}
            .fillMaxWidth()
            .padding(horizontal = PontusSpacing.l, vertical = PontusSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PontusSpacing.m),
    ) {
        Box(Modifier.size(IconSize)) {
            PontusImage(imageUrl, Modifier.fillMaxSize().clip(CircleShape))
            ChainBadge(chainId, null, Modifier.align(Alignment.BottomEnd).offset(BadgeOffset, BadgeOffset))
        }
        val fiatText: @Composable () -> Unit = {
            if (fiat != null) {
                Text(
                    fiat,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = mono),
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                amount,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono),
                color = colors.onSurfaceVariant,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (large) fiatText()
        }
        if (!large) fiatText()
    }
}
