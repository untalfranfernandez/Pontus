package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable

private val PontusShapes =
    Shapes(
        extraSmall = RoundedCornerShape(PontusRadius.skeleton),
        small = RoundedCornerShape(PontusRadius.chip),
        medium = RoundedCornerShape(PontusRadius.card),
        large = RoundedCornerShape(PontusRadius.sheet),
    )

@Composable
fun PontusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) PontusDarkColorScheme else PontusLightColorScheme,
        typography = pontusTypography(),
        shapes = PontusShapes,
        content = content,
    )
}
