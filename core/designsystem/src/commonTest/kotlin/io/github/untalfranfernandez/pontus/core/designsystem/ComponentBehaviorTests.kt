package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
abstract class ComponentBehaviorTests {
    @Test
    fun iconButtonsHaveDescriptionRoleAndTouchHeight() = runComposeUiTest { assertIconButtonSemantics() }

    @Test
    fun tabsExposeRoleAndSelectedState() = runComposeUiTest { assertTabSemantics() }

    @Test
    fun tabLabelDoesNotWrap() = runComposeUiTest { assertTabLabelDoesNotWrap() }

    @Test
    fun retryIsAButtonWithItsLabel() = runComposeUiTest { assertRetrySemantics() }

    @Test
    fun tokenRowHasNoTextOverflowAtDoubleFontScale() =
        runComposeUiTest { assertNoTextOverflowAtDoubleFontScale("token_row_font2x", expectedTextNodes = 3) }

    @Test
    fun nftCardHasNoTextOverflowAtDoubleFontScale() =
        runComposeUiTest { assertNoTextOverflowAtDoubleFontScale("nft_card_font2x", expectedTextNodes = 2) }

    @Test
    fun tokenRowEllipsizesWhenNotStacked() = runComposeUiTest { assertTokenRowEllipsizesWhenNotStacked() }

    @Test
    fun searchClearEmitsEmptyString() = runComposeUiTest { assertSearchClearEmitsEmptyString() }

    @Test
    fun tabClickSelectsIndex() = runComposeUiTest { assertTabClickSelectsIndex() }

    @Test
    fun addressCopyCallsOnCopy() = runComposeUiTest { assertAddressCopyCallsOnCopy() }
}
