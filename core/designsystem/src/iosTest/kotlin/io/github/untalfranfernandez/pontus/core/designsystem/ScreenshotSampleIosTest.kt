package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
class ScreenshotSampleIosTest {
    @Test
    fun light() = capture(darkTheme = false)

    @Test
    fun dark() = capture(darkTheme = true)

    private fun capture(darkTheme: Boolean) =
        runComposeUiTest {
            setContent { ScreenshotSample(darkTheme) }
            val name = if (darkTheme) "dark" else "light"
            onRoot().captureRoboImage(
                this,
                "src/iosTest/screenshots/sample_$name.png",
                RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f)),
            )
        }
}
