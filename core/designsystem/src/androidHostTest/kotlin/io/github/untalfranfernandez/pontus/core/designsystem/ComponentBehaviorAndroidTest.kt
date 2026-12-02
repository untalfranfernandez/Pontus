package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h900dp")
class ComponentBehaviorAndroidTest {
    @Test
    fun iconButtonsHaveDescriptionRoleAndTouchHeight() = runComposeUiTest { assertIconButtonSemantics() }

    @Test
    fun tabsExposeRoleAndSelectedState() = runComposeUiTest { assertTabSemantics() }

    @Test
    fun retryIsAButtonWithItsLabel() = runComposeUiTest { assertRetrySemantics() }

    @Test
    fun tokenRowHasNoTextOverflowAtDoubleFontScale() =
        runComposeUiTest { assertNoTextOverflowAtDoubleFontScale("token_row_font2x", expectedTextNodes = 3) }

    @Test
    fun nftCardHasNoTextOverflowAtDoubleFontScale() =
        runComposeUiTest { assertNoTextOverflowAtDoubleFontScale("nft_card_font2x", expectedTextNodes = 2) }
}
