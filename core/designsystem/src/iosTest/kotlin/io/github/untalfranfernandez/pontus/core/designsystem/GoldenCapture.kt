package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import io.github.takahirom.roborazzi.captureRoboImage

@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
fun captureGolden(
    name: String,
    darkTheme: Boolean,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) = runComposeUiTest {
    setContent { GoldenFrame(darkTheme, fontScale, content = content) }
    onNodeWithTag(GOLDEN_TAG).captureRoboImage(
        this,
        "src/iosTest/screenshots/${goldenFileName(name, darkTheme)}",
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f)),
    )
}

/** Light and dark goldens of the scene with the same name. */
fun captureGoldens(name: String) {
    captureGolden(name, darkTheme = false) { GoldenScene(name) }
    captureGolden(name, darkTheme = true) { GoldenScene(name) }
}

/** Criterion 4 golden: light theme at 200% font scale. */
fun captureDoubleFontScaleGolden(name: String) {
    captureGolden(name, darkTheme = false, fontScale = DOUBLE_FONT_SCALE) { GoldenScene(name) }
}
