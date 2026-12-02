package io.github.untalfranfernandez.pontus.feature.search

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SMALL = "0x14c8959f87ae2daef4161dbb667e4000244d9ccc"

@OptIn(ExperimentalTestApi::class)
abstract class SearchScreenTests {
    private fun ComposeUiTest.showScreen(): List<String> {
        val navigated = mutableListOf<String>()
        val viewModel = SearchViewModel()
        setContent { SearchScreen({ navigated += it }, viewModel = viewModel) }
        return navigated
    }

    @Test
    fun typingShortAddressShowsErrorAndKeepsSubmitDisabled() =
        runComposeUiTest {
            showScreen()
            onNodeWithText("View holdings").assertIsNotEnabled()
            onNode(hasSetTextAction()).performTextInput("0x123")
            onNodeWithText("Address must be 42 characters (0x + 40 hex)").assertExists()
            onNodeWithText("View holdings").assertIsNotEnabled()
        }

    @Test
    fun validInputEnablesSubmitAndNavigates() =
        runComposeUiTest {
            val navigated = showScreen()
            onNode(hasSetTextAction()).performTextInput(SMALL)
            onNodeWithText("View holdings").assertIsEnabled().performClick()
            waitForIdle()
            assertEquals(listOf(SMALL), navigated)
        }

    @Test
    fun imeGoOnValidInputNavigates() =
        runComposeUiTest {
            val navigated = showScreen()
            onNode(hasSetTextAction()).performTextInput(SMALL)
            onNode(hasSetTextAction()).performImeAction()
            waitForIdle()
            assertEquals(listOf(SMALL), navigated)
        }

    @Test
    fun tappingSmallWalletNavigatesWithItsAddress() =
        runComposeUiTest {
            val navigated = showScreen()
            onNodeWithText("Small wallet").performClick()
            waitForIdle()
            assertEquals(listOf(SMALL), navigated)
        }
}
