package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage

@OptIn(ExperimentalTestApi::class)
actual fun captureGolden(
    name: String,
    darkTheme: Boolean,
) = runComposeUiTest {
    setContent { GoldenFrame(darkTheme) { WalletGoldenScene(name) } }
    onNodeWithTag(GOLDEN_TAG).captureRoboImage(
        "src/androidHostTest/screenshots/${goldenFileName(name, darkTheme)}",
        roborazziOptions = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f)),
    )
}
