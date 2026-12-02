package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Light = iOS app tokens, dark = web OS2 tokens (docs/design/opensea-design-system.md section 2).
// Material roles reused for design tokens: surfaceContainer = secondary button / field fill,
// surfaceContainerHigh = skeleton bar, surfaceContainerHighest = icon tile, outlineVariant = hairline.
private const val LIGHT_BLUE = 0xFF2081E2L
private const val LIGHT_INK = 0xFF04111DL
private const val LIGHT_CARD = 0xFFFBFDFEL
private const val LIGHT_FIELD = 0xFFF5F5F5L
private const val LIGHT_HAIRLINE = 0xFFE5E8EBL
private const val LIGHT_TEXT_SECONDARY = 0xFF545D66L
private const val LIGHT_TEXT_TERTIARY = 0xFF8A939BL
private const val LIGHT_SKELETON = 0xFFEEF0F2L
private const val LIGHT_NEGATIVE = 0xFFEB5757L
private const val LIGHT_NEGATIVE_TINT = 0xFFFDECECL

private const val DARK_BLUE = 0xFF0086FFL
private const val DARK_BACKGROUND = 0xFF101010L
private const val DARK_SURFACE = 0xFF141414L
private const val DARK_RAISED = 0xFF1C1C1EL
private const val DARK_HIGHEST = 0xFF24242CL
private const val DARK_HAIRLINE = 0xFF272729L
private const val DARK_SKELETON = 0xFF18181CL
private const val DARK_TEXT_SECONDARY = 0xFFC4C4C4L
private const val DARK_TEXT_TERTIARY = 0xFF8A8A8AL
private const val DARK_NEGATIVE = 0xFFED3B4DL
private const val DARK_NEGATIVE_TINT = 0xFF3A1A1EL

internal val PontusLightColorScheme: ColorScheme =
    lightColorScheme(
        primary = Color(LIGHT_BLUE),
        onPrimary = Color.White,
        background = Color.White,
        onBackground = Color(LIGHT_INK),
        surface = Color(LIGHT_CARD),
        onSurface = Color(LIGHT_INK),
        surfaceVariant = Color(LIGHT_FIELD),
        onSurfaceVariant = Color(LIGHT_TEXT_SECONDARY),
        surfaceContainer = Color(LIGHT_FIELD),
        surfaceContainerHigh = Color(LIGHT_SKELETON),
        surfaceContainerHighest = Color(LIGHT_FIELD),
        outline = Color(LIGHT_TEXT_TERTIARY),
        outlineVariant = Color(LIGHT_HAIRLINE),
        error = Color(LIGHT_NEGATIVE),
        errorContainer = Color(LIGHT_NEGATIVE_TINT),
        onErrorContainer = Color(LIGHT_NEGATIVE),
    )

internal val PontusDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = Color(DARK_BLUE),
        onPrimary = Color.White,
        background = Color(DARK_BACKGROUND),
        onBackground = Color.White,
        surface = Color(DARK_SURFACE),
        onSurface = Color.White,
        surfaceVariant = Color(DARK_RAISED),
        onSurfaceVariant = Color(DARK_TEXT_SECONDARY),
        surfaceContainer = Color(DARK_RAISED),
        surfaceContainerHigh = Color(DARK_SKELETON),
        surfaceContainerHighest = Color(DARK_HIGHEST),
        outline = Color(DARK_TEXT_TERTIARY),
        outlineVariant = Color(DARK_HAIRLINE),
        error = Color(DARK_NEGATIVE),
        errorContainer = Color(DARK_NEGATIVE_TINT),
        onErrorContainer = Color(DARK_NEGATIVE),
    )
