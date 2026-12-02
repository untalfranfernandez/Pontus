package io.github.untalfranfernandez.pontus.feature.search

import androidx.compose.runtime.Composable
import io.github.untalfranfernandez.pontus.core.domain.InvalidAddressReason
import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import io.github.untalfranfernandez.pontus.core.domain.WalletAddressParseResult

private const val VALID_INPUT = "0x14c8959f87ae2daef4161dbb667e4000244d9ccc"

private fun state(
    input: String,
    error: InvalidAddressReason? = null,
) = SearchUiState(
    input = input,
    error = error,
    canSubmit = WalletAddress.parse(input) is WalletAddressParseResult.Valid,
    sampleWallets = SampleWallets.all,
)

@Composable
fun GoldenScene(name: String) {
    val state =
        when (name) {
            "search_empty" -> state("")
            "search_invalid" -> state("0x123", InvalidAddressReason.WrongLength)
            "search_valid", "search_valid_font2x" -> state(VALID_INPUT)
            else -> error("unknown golden scene $name")
        }
    SearchContent(state, {}, {}, {})
}
