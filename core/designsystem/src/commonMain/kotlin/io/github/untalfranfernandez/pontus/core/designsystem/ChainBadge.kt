package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import pontus.core.designsystem.generated.resources.Res
import pontus.core.designsystem.generated.resources.chain_arbitrum
import pontus.core.designsystem.generated.resources.chain_base
import pontus.core.designsystem.generated.resources.chain_ethereum
import pontus.core.designsystem.generated.resources.chain_fallback
import pontus.core.designsystem.generated.resources.chain_optimism
import pontus.core.designsystem.generated.resources.chain_polygon

private val BadgeSize = 16.dp
private val RingWidth = 1.5.dp

// Chain ids are lowercase slugs; an unknown id draws the neutral fallback logo.
private fun chainLogo(chainId: String): DrawableResource =
    when (chainId.lowercase()) {
        "ethereum" -> Res.drawable.chain_ethereum
        "polygon" -> Res.drawable.chain_polygon
        "base" -> Res.drawable.chain_base
        "arbitrum" -> Res.drawable.chain_arbitrum
        "optimism" -> Res.drawable.chain_optimism
        else -> Res.drawable.chain_fallback
    }

/**
 * Round chain logo with a background-coloured ring. Size it through [modifier];
 * a null [contentDescription] is decorative.
 */
@Composable
fun ChainBadge(
    chainId: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(BadgeSize).background(MaterialTheme.colorScheme.background, CircleShape).padding(RingWidth)) {
        Image(painterResource(chainLogo(chainId)), contentDescription, Modifier.fillMaxSize())
    }
}
