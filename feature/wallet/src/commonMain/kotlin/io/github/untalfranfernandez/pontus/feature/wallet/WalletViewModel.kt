package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.untalfranfernandez.pontus.core.data.HoldingsRepository
import io.github.untalfranfernandez.pontus.core.data.HoldingsState
import io.github.untalfranfernandez.pontus.core.data.SectionState
import io.github.untalfranfernandez.pontus.core.domain.EvmAddress
import io.github.untalfranfernandez.pontus.core.domain.FiatValue
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.Token
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import io.github.untalfranfernandez.pontus.core.domain.toCompactString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Rows within this many of the end trigger the next page. */
internal const val LOAD_MORE_THRESHOLD = 10
private const val STOP_TIMEOUT_MILLIS = 5_000L
private const val FIAT_DECIMALS = 2

/** A token as a row shows it. */
internal data class TokenItem(
    val name: String,
    val amount: String,
    val fiat: String?,
    val imageUrl: String?,
    val chainId: String,
)

internal sealed interface TokensUi {
    data object Loading : TokensUi

    data object Empty : TokensUi

    data class Failed(
        val message: String,
    ) : TokensUi

    data class Loaded(
        val items: List<TokenItem>,
        val loadingMore: Boolean,
        val loadMoreError: String?,
    ) : TokensUi
}

/** [tokenCount] and [nftCount] are null until their section loaded; NFTs count the loaded chains only. */
internal data class WalletUiState(
    val address: String,
    val tokens: TokensUi,
    val refreshing: Boolean,
    val nftCount: Int?,
) {
    val tokenCount: Int?
        get() =
            when (tokens) {
                is TokensUi.Loaded -> tokens.items.size
                TokensUi.Empty -> 0
                else -> null
            }
}

internal class WalletViewModel(
    private val address: WalletAddress,
    private val repository: HoldingsRepository,
) : ViewModel() {
    // a refresh from Failed has no refreshing section: the pull itself holds the indicator until the load settles
    private val refreshRequested = MutableStateFlow(false)

    val state: StateFlow<WalletUiState> =
        repository
            .holdings(address)
            .combine(refreshRequested) { holdings, requested ->
                holdings.toUi(address.text()).let { it.copy(refreshing = it.refreshing || requested) }
            }.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                WalletUiState(address.text(), TokensUi.Loading, false, null),
            )

    /** Call for each row as it is shown; near the end of the list it loads the next page. */
    fun onItemShown(index: Int) {
        val tokens = state.value.tokens
        // an error footer owns the retry: scrolling must not retry behind its back
        if (tokens !is TokensUi.Loaded || tokens.loadMoreError != null) return
        if (index >= tokens.items.size - LOAD_MORE_THRESHOLD) {
            repository.loadMoreTokens(address)
        }
    }

    fun refresh() {
        refreshRequested.value = true
        repository.refresh(address)
        viewModelScope.launch {
            // the refresh runs on the repository's dispatcher: wait for it to start, then to settle
            repository.holdings(address).first { it.isBusy() }
            repository.holdings(address).first { !it.isBusy() }
            refreshRequested.value = false
        }
    }

    fun retry() = repository.retryTokens(address)

    fun retryLoadMore() = repository.loadMoreTokens(address)
}

private fun WalletAddress.text(): String =
    when (this) {
        is EvmAddress -> value
    }

private fun HoldingsState.toUi(address: String): WalletUiState {
    val section = tokens
    val loadedNfts = nfts.values.filterIsInstance<SectionState.Loaded<*>>()
    return WalletUiState(
        address = address,
        tokens =
            when (section) {
                SectionState.Loading -> {
                    TokensUi.Loading
                }

                is SectionState.Failed -> {
                    TokensUi.Failed(section.error.userMessage())
                }

                is SectionState.Loaded -> {
                    if (section.items.isEmpty()) {
                        TokensUi.Empty
                    } else {
                        TokensUi.Loaded(
                            section.items.map { it.toItem() },
                            section.loadingMore,
                            section.loadMoreError?.userMessage(),
                        )
                    }
                }
            },
        refreshing = (section as? SectionState.Loaded)?.refreshing == true || loadedNfts.any { it.refreshing },
        nftCount = loadedNfts.takeIf { it.isNotEmpty() }?.sumOf { it.items.size },
    )
}

private fun HoldingsError.userMessage(): String =
    when (this) {
        is HoldingsError.InvalidAddress -> "That address looks invalid"
        is HoldingsError.Unauthorized -> "Access denied"
        is HoldingsError.RateLimited -> "Too many requests. Try again soon"
        is HoldingsError.Network -> "Connection problem"
        is HoldingsError.Server -> "Server error. Try again"
        is HoldingsError.Unexpected -> "Something went wrong"
    }

private fun Token.toItem(): TokenItem {
    val shownAmount = "${amount.toCompactString()} $symbol"
    return TokenItem(name, shownAmount, fiatValue?.display(), imageUrl, chain.id)
}

// shortcut: cents only and just the dollar sign, add a currency formatter with fiat totals
private fun FiatValue.display(): String {
    if (currency != "USD") return "$amount $currency"
    val cents = amount.substringAfter('.', "").take(FIAT_DECIMALS).padEnd(FIAT_DECIMALS, '0')
    return "$${amount.substringBefore('.')}.$cents"
}

private fun HoldingsState.isBusy(): Boolean =
    (listOf(tokens) + nfts.values).any {
        it is SectionState.Loading || (it as? SectionState.Loaded<*>)?.refreshing == true
    }
