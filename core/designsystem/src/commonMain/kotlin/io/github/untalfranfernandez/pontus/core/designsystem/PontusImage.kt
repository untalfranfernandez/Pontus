package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import coil3.compose.AsyncImage

private const val LARGE_FONT_SCALE = 1.5f

/** True when the user's font scale is large enough that rows stack and names wrap instead of truncating. */
@Composable
internal fun isLargeFont(): Boolean = LocalDensity.current.fontScale > LARGE_FONT_SCALE

/** A null [imageUrl] draws the placeholder without touching Coil, so goldens need no network (D8). */
@Composable
internal fun PontusImage(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    if (imageUrl == null) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh))
    } else {
        AsyncImage(imageUrl, null, modifier, contentScale = ContentScale.Crop)
    }
}
