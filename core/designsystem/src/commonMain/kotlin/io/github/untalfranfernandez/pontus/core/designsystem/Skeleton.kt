package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

private val BarHeight = 8.dp
private val IconSize = 40.dp
private val NameBarWidth = 140.dp
private val AmountBarWidth = 90.dp
private val ValueBarWidth = 56.dp
private val CardNameBarWidth = 100.dp

// Static on purpose: no shimmer, so goldens are deterministic (D8).
@Composable
private fun Bar(modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(
                BarHeight,
            ).clip(RoundedCornerShape(PontusRadius.skeleton))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

/** Placeholder shaped like [TokenRow]. */
@Composable
fun SkeletonRow(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = PontusSpacing.l, vertical = PontusSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PontusSpacing.m),
    ) {
        Box(Modifier.size(IconSize).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PontusSpacing.s)) {
            Bar(Modifier.width(NameBarWidth))
            Bar(Modifier.width(AmountBarWidth))
        }
        Bar(Modifier.width(ValueBarWidth))
    }
}

/** Placeholder shaped like [NftCard]. Width comes from the caller. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(PontusRadius.card))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Spacer(Modifier.height(PontusSpacing.m))
        Bar(Modifier.width(CardNameBarWidth))
        Spacer(Modifier.height(PontusSpacing.s))
        Bar(Modifier.width(AmountBarWidth))
    }
}
