package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val MinTouchHeight = 48.dp
private val NarrowTabsWidth = 80.dp
const val DOUBLE_FONT_SCALE = 2f
private const val NAME_LENGTH = 40
private const val LONG_FONT_SCALE = 1.3f

private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

/** Criterion 6: icon-only buttons carry the supplied description, Role.Button and a 48.dp touch height. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertIconButtonSemantics() {
    setContent {
        PontusTheme(darkTheme = false) {
            SearchField("abc", {}, "Search", "Clear search")
            AddressText(SAMPLE_ADDRESS, "Copy address", {})
        }
    }
    listOf("Clear search", "Copy address").forEach {
        onNodeWithContentDescription(it).assertHasClickAction().assert(isButton).assertHeightIsAtLeast(MinTouchHeight)
    }
}

/** Criterion 6: tabs expose Role.Tab and selected state, keeping their text as the label. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertTabSemantics() {
    setContent { PontusTheme(darkTheme = false) { UnderlineTabs(listOf("Tokens", "NFTs"), 1, {}) } }
    val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    onNodeWithText("Tokens").assert(isTab).assertIsNotSelected()
    onNodeWithText("NFTs").assert(isTab).assertIsSelected()
}

/** Criterion 6: a tab squeezed below its label width clips on one line instead of wrapping. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertTabLabelDoesNotWrap() {
    setContent {
        PontusTheme(darkTheme = false) {
            UnderlineTabs(listOf("Long tab label", "Another label"), 0, {}, Modifier.width(NarrowTabsWidth))
        }
    }
    val layouts = textLayouts()
    assertEquals(2, layouts.size)
    layouts.forEach { (layout, _) ->
        assertEquals(1, layout.lineCount, "'${layout.layoutInput.text.text}' wrapped")
    }
}

/** Criterion 6: Retry is a clickable button labelled by its text. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertRetrySemantics() {
    setContent { PontusTheme(darkTheme = false) { ErrorState("Oops", "Failed", "Retry", {}) } }
    onNodeWithText("Retry").assertHasClickAction().assert(isButton)
}

/**
 * Criterion 4: at fontScale 2 in a 360.dp box, no text node overflows its height or is ellipsized,
 * none leaves the box and no two overlap.
 * Used for the TokenRow and NftCard scenes that also have the `font2x` goldens.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertNoTextOverflowAtDoubleFontScale(
    scene: String,
    expectedTextNodes: Int,
) {
    assertEquals(NAME_LENGTH, LONG_NAME.length)
    setContent { GoldenFrame(darkTheme = false, fontScale = DOUBLE_FONT_SCALE) { GoldenScene(scene, Modifier) } }
    val rootBounds = onNodeWithTag(GOLDEN_TAG).fetchSemanticsNode().boundsInRoot
    val texts = textLayouts()
    assertEquals(expectedTextNodes, texts.size)
    texts.forEach { (layout, bounds) ->
        val text = layout.layoutInput.text.text
        // hasVisualOverflow is not used: it also fires for shrink-wrapped text whose width is below the paragraph width
        assertFalse(layout.didOverflowHeight, "$text overflows its height")
        assertTrue((0 until layout.lineCount).none(layout::isLineEllipsized), "$text is ellipsized")
        assertTrue(bounds.right <= rootBounds.right && bounds.left >= rootBounds.left, "$bounds leaves $rootBounds")
    }
    texts.forEachIndexed { i, (_, a) ->
        texts.drop(i + 1).forEach { (_, b) -> assertFalse(a.overlaps(b), "$a overlaps $b") }
    }
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.textLayouts(): List<Pair<TextLayoutResult, Rect>> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
            layouts.single() to node.boundsInRoot
        }

/**
 * Criterion 4: below the stacking threshold (fontScale 1.3) a long amount and fiat share one line with the name,
 * so each text either fits or is ellipsized: none is silently clipped.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertTokenRowEllipsizesWhenNotStacked() {
    setContent {
        GoldenFrame(darkTheme = false, fontScale = LONG_FONT_SCALE) {
            TokenRow(LONG_NAME, LONG_AMOUNT, LONG_FIAT, null, "polygon")
        }
    }
    val rootBounds = onNodeWithTag(GOLDEN_TAG).fetchSemanticsNode().boundsInRoot
    val texts = textLayouts()
    assertEquals(3, texts.size)
    texts.forEach { (layout, bounds) ->
        val text = layout.layoutInput.text.text
        // didOverflowWidth/Height are unreliable here (maxLines = 1 trips the height one, shrink-wrap the width one)
        val last = layout.lineCount - 1
        val fits = layout.getLineEnd(last) == text.length && layout.getLineRight(last) <= layout.size.width
        assertTrue(layout.isLineEllipsized(last) || fits, "$text is clipped without an ellipsis")
        assertTrue(bounds.right <= rootBounds.right, "$bounds leaves $rootBounds")
    }
}

/** SearchField's clear button emits "". */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertSearchClearEmitsEmptyString() {
    val emitted = mutableListOf<String>()
    setContent { PontusTheme(darkTheme = false) { SearchField("abc", { emitted += it }, "Search", "Clear search") } }
    onNodeWithContentDescription("Clear search").performClick()
    assertEquals(listOf(""), emitted)
}

/** Clicking a tab reports its index. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertTabClickSelectsIndex() {
    val selected = mutableListOf<Int>()
    setContent { PontusTheme(darkTheme = false) { UnderlineTabs(listOf("Tokens", "NFTs"), 0, { selected += it }) } }
    onNodeWithText("NFTs").performClick()
    assertEquals(listOf(1), selected)
}

/** AddressText's copy button calls onCopy. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertAddressCopyCallsOnCopy() {
    var copies = 0
    setContent { PontusTheme(darkTheme = false) { AddressText(SAMPLE_ADDRESS, "Copy address", { copies++ }) } }
    onNodeWithContentDescription("Copy address").performClick()
    assertEquals(1, copies)
}
