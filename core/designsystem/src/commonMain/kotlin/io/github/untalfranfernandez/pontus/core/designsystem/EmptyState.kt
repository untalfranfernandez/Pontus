package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import pontus.core.designsystem.generated.resources.Res
import pontus.core.designsystem.generated.resources.ic_empty

private val TileSize = 48.dp
private val TileIconSize = 24.dp
private val TileRadius = 10.dp
private val MessageWidth = 280.dp

/** Icon tile, title, message and an optional secondary action. Strings come from the caller (D11). */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    StateLayout(
        StateTile(
            Res.drawable.ic_empty,
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurface,
        ),
        title,
        message,
        modifier,
    ) {
        if (actionLabel != null && onAction != null) SecondaryButton(actionLabel, onAction)
    }
}

/** Icon tile appearance of an [EmptyState] or [ErrorState]. */
internal class StateTile(
    val icon: DrawableResource,
    val tileColor: Color,
    val iconColor: Color,
)

/** Shared by [EmptyState] and [ErrorState]. */
@Composable
internal fun StateLayout(
    tile: StateTile,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxWidth().padding(PontusSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PontusSpacing.m),
    ) {
        Box(
            Modifier.size(TileSize).background(tile.tileColor, RoundedCornerShape(TileRadius)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(tile.icon), null, Modifier.size(TileIconSize), tile.iconColor)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            message,
            Modifier.widthIn(max = MessageWidth),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}
