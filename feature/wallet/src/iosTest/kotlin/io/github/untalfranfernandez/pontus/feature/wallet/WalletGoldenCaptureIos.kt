package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import io.github.takahirom.roborazzi.captureRoboImage

@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
actual fun captureGolden(
    name: String,
    darkTheme: Boolean,
) = runComposeUiTest {
    setContent { GoldenFrame(darkTheme) { WalletGoldenScene(name) } }
    onNodeWithTag(GOLDEN_TAG).captureRoboImage(
        this,
        "src/iosTest/screenshots/${goldenFileName(name, darkTheme)}",
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f)),
    )
}
