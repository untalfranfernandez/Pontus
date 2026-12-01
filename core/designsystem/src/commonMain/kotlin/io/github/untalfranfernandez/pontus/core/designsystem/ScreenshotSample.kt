package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SIZE = 120.dp
private const val LIGHT_BACKGROUND = 0xFFE3F2FDL
private const val DARK_BACKGROUND = 0xFF1B2A41L

/** Throwaway composable that proves the screenshot pipeline; real components arrive with T10. */
@Composable
internal fun ScreenshotSample(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(SIZE).background(Color(if (darkTheme) DARK_BACKGROUND else LIGHT_BACKGROUND)),
        contentAlignment = Alignment.Center,
    ) {
        Text("Pontus", color = if (darkTheme) Color.White else Color.Black)
    }
}
