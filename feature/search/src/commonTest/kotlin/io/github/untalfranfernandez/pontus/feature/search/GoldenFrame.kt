package io.github.untalfranfernandez.pontus.feature.search

// shortcut: golden helpers are copied from core:designsystem's test source sets,
// move them to a shared test module when a third module needs goldens.

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.untalfranfernandez.pontus.core.designsystem.PontusTheme

const val GOLDEN_TAG = "golden"

/** Shared by both platform `captureGolden` helpers: themed 360.dp-wide box, the node that gets captured. */
@Composable
fun GoldenFrame(
    darkTheme: Boolean,
    fontScale: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
        PontusTheme(darkTheme) {
            Surface(modifier.width(360.dp).testTag(GOLDEN_TAG), color = MaterialTheme.colorScheme.background) {
                content()
            }
        }
    }
}

fun goldenFileName(
    name: String,
    darkTheme: Boolean,
): String = "${name}_${if (darkTheme) "dark" else "light"}.png"
