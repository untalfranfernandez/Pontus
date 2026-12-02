package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import pontus.core.designsystem.generated.resources.Res
import pontus.core.designsystem.generated.resources.inter_medium
import pontus.core.designsystem.generated.resources.inter_regular
import pontus.core.designsystem.generated.resources.inter_semibold
import pontus.core.designsystem.generated.resources.jetbrains_mono_medium
import pontus.core.designsystem.generated.resources.jetbrains_mono_regular
import pontus.core.designsystem.generated.resources.jetbrains_mono_semibold

@Composable
internal fun interFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )

/** Monospace, so digits are tabular (D4). Use for amounts, fiat values and addresses. */
@Composable
fun pontusMonoFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(Res.font.jetbrains_mono_medium, FontWeight.Medium),
        Font(Res.font.jetbrains_mono_semibold, FontWeight.SemiBold),
    )

private class Step(
    val weight: FontWeight,
    val size: TextUnit,
    val line: TextUnit,
)

private val DisplayL = Step(FontWeight.SemiBold, 28.sp, 34.sp)
private val TitleL = Step(FontWeight.SemiBold, 22.sp, 28.sp)
private val TitleM = Step(FontWeight.SemiBold, 18.sp, 24.sp)
private val TitleS = Step(FontWeight.SemiBold, 15.sp, 20.sp)
private val Body = Step(FontWeight.Normal, 14.sp, 20.sp)
private val Label = Step(FontWeight.Medium, 14.sp, 18.sp)
private val Caption = Step(FontWeight.Normal, 12.sp, 16.sp)
private val Overline = Step(FontWeight.Medium, 11.sp, 14.sp)
private val OverlineTracking = 0.5.sp

private fun Step.style(family: FontFamily): TextStyle {
    val fontSize = size
    return TextStyle(fontFamily = family, fontWeight = weight, fontSize = fontSize, lineHeight = line)
}

// Scale from docs/design/opensea-design-system.md section 3:
// displayL=displaySmall, titleL=titleLarge, titleM=titleMedium, titleS=titleSmall,
// body=bodyMedium (also bodyLarge, Material's default Text style), label=labelLarge, caption=bodySmall,
// overline=labelSmall (mono).
// Unmapped Material slots reuse the nearest step so a bare Text() is never the platform font.
@Composable
internal fun pontusTypography(): Typography {
    val inter = interFontFamily()
    return Typography(
        displaySmall = DisplayL.style(inter),
        titleLarge = TitleL.style(inter),
        titleMedium = TitleM.style(inter),
        titleSmall = TitleS.style(inter),
        bodyLarge = Body.style(inter),
        bodyMedium = Body.style(inter),
        displayLarge = DisplayL.style(inter),
        displayMedium = DisplayL.style(inter),
        headlineLarge = TitleL.style(inter),
        headlineMedium = TitleL.style(inter),
        headlineSmall = TitleM.style(inter),
        labelLarge = Label.style(inter),
        labelMedium = Label.style(inter),
        bodySmall = Caption.style(inter),
        labelSmall =
            Overline
                .style(pontusMonoFontFamily())
                .copy(letterSpacing = OverlineTracking),
    )
}
