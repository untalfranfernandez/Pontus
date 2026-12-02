package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.untalfranfernandez.pontus.core.designsystem.PontusTheme

const val GOLDEN_TAG = "golden"

/** Records or verifies the golden [name] on this platform; implemented per platform's capture library. */
expect fun captureGolden(
    name: String,
    darkTheme: Boolean,
)

/** Light and dark goldens of the scene with the same name. */
fun captureGoldens(name: String) {
    captureGolden(name, darkTheme = false)
    captureGolden(name, darkTheme = true)
}

fun goldenFileName(
    name: String,
    darkTheme: Boolean,
): String = "${name}_${if (darkTheme) "dark" else "light"}.png"

/** Themed phone-sized box, the node that gets captured. */
@Composable
fun GoldenFrame(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    PontusTheme(darkTheme) {
        Surface(modifier.size(360.dp, 640.dp).testTag(GOLDEN_TAG), color = MaterialTheme.colorScheme.background) {
            content()
        }
    }
}
