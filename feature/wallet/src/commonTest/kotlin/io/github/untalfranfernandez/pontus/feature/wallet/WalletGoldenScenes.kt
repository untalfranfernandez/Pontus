package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.compose.runtime.Composable

private const val ADDRESS = "0xd8da6bf26964af9d7eed9e03e53415d37aa96045"

private val tokens =
    listOf(
        TokenItem("Ethereum", "12.3456 ETH", "$20,401.87", null, "ethereum"),
        TokenItem("USD Coin", "5,000.0000 USDC", "$5,000.00", null, "base"),
        TokenItem("Polygon", "1,204.5000 POL", "$310.12", null, "polygon"),
        TokenItem("Arbitrum", "88.0000 ARB", null, null, "arbitrum"),
        TokenItem("Optimism", "<0.0001 OP", "$0.00", null, "optimism"),
    )

private fun state(tokensUi: TokensUi) =
    WalletUiState(
        address = ADDRESS,
        tokens = tokensUi,
        refreshing = false,
        tokenCount = (tokensUi as? TokensUi.Loaded)?.items?.size,
        nftCount = (tokensUi as? TokensUi.Loaded)?.let { 12 },
    )

/** One scene per golden name; the screen is stateless, so each is a fixed [WalletUiState]. */
@Composable
fun WalletGoldenScene(name: String) {
    val state =
        when (name) {
            "wallet_loading" -> state(TokensUi.Loading)
            "wallet_loaded" -> state(TokensUi.Loaded(tokens, loadingMore = false, loadMoreError = null))
            "wallet_empty" -> state(TokensUi.Empty)
            "wallet_error" -> state(TokensUi.Failed("Connection problem"))
            else -> error("Unknown wallet golden scene: $name")
        }
    WalletScreen(state, {}, {}, {}, {})
}
