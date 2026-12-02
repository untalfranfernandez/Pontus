package io.github.untalfranfernandez.pontus.feature.search

import androidx.lifecycle.ViewModel
import io.github.untalfranfernandez.pontus.core.domain.EvmAddress
import io.github.untalfranfernandez.pontus.core.domain.InvalidAddressReason
import io.github.untalfranfernandez.pontus.core.domain.SampleWallet
import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import io.github.untalfranfernandez.pontus.core.domain.WalletAddressParseResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/** [error] is null while the input is empty: a blank field is not an error. */
data class SearchUiState(
    val input: String,
    val error: InvalidAddressReason?,
    val canSubmit: Boolean,
    val sampleWallets: List<SampleWallet>,
)

class SearchViewModel : ViewModel() {
    private val state = MutableStateFlow(searchUiState(""))
    val uiState: StateFlow<SearchUiState> = state.asStateFlow()

    private val navigationEvents = Channel<String>(Channel.BUFFERED)

    /** One-shot: the lowercase address of the Wallet to open. */
    val navigation: Flow<String> = navigationEvents.receiveAsFlow()

    fun onInputChange(input: String) = state.update { searchUiState(input) }

    fun onSubmit() {
        val parsed = WalletAddress.parse(state.value.input)
        if (parsed is WalletAddressParseResult.Valid) {
            navigationEvents.trySend(
                when (val a = parsed.address) {
                    is EvmAddress -> a.value
                },
            )
        }
    }

    fun onSampleWalletClick(wallet: SampleWallet) {
        navigationEvents.trySend(wallet.address.value)
    }
}

internal fun searchUiState(input: String): SearchUiState {
    val parsed = WalletAddress.parse(input)
    val reason = (parsed as? WalletAddressParseResult.Invalid)?.reason
    return SearchUiState(
        input = input,
        error = reason.takeIf { it != InvalidAddressReason.Empty },
        canSubmit = parsed is WalletAddressParseResult.Valid,
        sampleWallets = SampleWallets.all,
    )
}
