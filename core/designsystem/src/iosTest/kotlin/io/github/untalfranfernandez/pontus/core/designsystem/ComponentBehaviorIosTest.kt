package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ComponentBehaviorIosTest {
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
