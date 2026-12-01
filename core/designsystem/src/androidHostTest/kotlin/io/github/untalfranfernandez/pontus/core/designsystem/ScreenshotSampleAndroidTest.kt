package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotSampleAndroidTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun light() = capture(darkTheme = false)

    @Test
    fun dark() = capture(darkTheme = true)

    private fun capture(darkTheme: Boolean) {
        composeRule.setContent { ScreenshotSample(darkTheme) }
        val name = if (darkTheme) "dark" else "light"
        composeRule.onRoot().captureRoboImage(
            "src/androidHostTest/screenshots/sample_$name.png",
            roborazziOptions =
                RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f)),
        )
    }
}
