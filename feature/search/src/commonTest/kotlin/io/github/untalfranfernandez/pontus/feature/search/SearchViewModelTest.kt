package io.github.untalfranfernandez.pontus.feature.search

import io.github.untalfranfernandez.pontus.core.domain.InvalidAddressReason
import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SMALL = "0x14c8959f87ae2daef4161dbb667e4000244d9ccc"

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private fun TestScope.emissions(viewModel: SearchViewModel): List<String> {
        val emitted = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.navigation.collect { emitted += it }
        }
        return emitted
    }

    @Test
    fun startsEmptyWithoutErrorAndWithSampleWallets() {
        val state = SearchViewModel().uiState.value
        assertEquals("", state.input)
        assertNull(state.error)
        assertFalse(state.canSubmit)
        assertEquals(SampleWallets.all, state.sampleWallets)
    }

    @Test
    fun eachInvalidReasonIsReportedAndBlocksSubmit() {
        val cases =
            mapOf(
                "abc" to InvalidAddressReason.MissingPrefix,
                "0x123" to InvalidAddressReason.WrongLength,
                "0x" + "g".repeat(40) to InvalidAddressReason.NonHex,
            )
        for ((input, reason) in cases) {
            val viewModel = SearchViewModel()
            viewModel.onInputChange(input)
            assertEquals(reason, viewModel.uiState.value.error, input)
            assertFalse(viewModel.uiState.value.canSubmit, input)
        }
    }

    @Test
    fun blankInputShowsNoError() {
        val viewModel = SearchViewModel()
        viewModel.onInputChange("   ")
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun paddedValidInputCanSubmitAndEmitsTrimmedLowercaseAddress() =
        runTest {
            val viewModel = SearchViewModel()
            val emitted = emissions(viewModel)
            viewModel.onInputChange("  ${SMALL.uppercase().replaceFirst("0X", "0x")}  ")
            assertTrue(viewModel.uiState.value.canSubmit)
            assertNull(viewModel.uiState.value.error)
            viewModel.onSubmit()
            assertEquals(listOf(SMALL), emitted)
        }

    @Test
    fun checksumCaseInputEmitsLowercase() =
        runTest {
            val viewModel = SearchViewModel()
            val emitted = emissions(viewModel)
            viewModel.onInputChange("0x14c8959F87aE2dAeF4161DbB667e4000244d9CcC")
            viewModel.onSubmit()
            assertEquals(listOf(SMALL), emitted)
        }

    @Test
    fun submitWhileInvalidEmitsNothing() =
        runTest {
            val viewModel = SearchViewModel()
            val emitted = emissions(viewModel)
            viewModel.onSubmit()
            viewModel.onInputChange("0x123")
            viewModel.onSubmit()
            assertEquals(emptyList(), emitted)
        }

    @Test
    fun sampleWalletClickEmitsItsLowercaseAddress() =
        runTest {
            val viewModel = SearchViewModel()
            val emitted = emissions(viewModel)
            viewModel.onSampleWalletClick(SampleWallets.SmallWallet)
            assertEquals(listOf(SMALL), emitted)
        }

    @Test
    fun submittingTheSameAddressTwiceEmitsTwice() =
        runTest {
            val viewModel = SearchViewModel()
            val emitted = emissions(viewModel)
            viewModel.onInputChange(SMALL)
            viewModel.onSubmit()
            viewModel.onSubmit()
            assertEquals(listOf(SMALL, SMALL), emitted)
        }
}
