package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.untalfranfernandez.pontus.core.data.HoldingsRepository
import io.github.untalfranfernandez.pontus.core.designsystem.AddressText
import io.github.untalfranfernandez.pontus.core.designsystem.EmptyState
import io.github.untalfranfernandez.pontus.core.designsystem.ErrorState
import io.github.untalfranfernandez.pontus.core.designsystem.Identicon
import io.github.untalfranfernandez.pontus.core.designsystem.PontusSpacing
import io.github.untalfranfernandez.pontus.core.designsystem.PontusTextButton
import io.github.untalfranfernandez.pontus.core.designsystem.SkeletonRow
import io.github.untalfranfernandez.pontus.core.designsystem.TokenRow
import io.github.untalfranfernandez.pontus.core.designsystem.UnderlineTabs
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import io.github.untalfranfernandez.pontus.core.domain.WalletAddressParseResult
import kotlinx.coroutines.launch

private const val SKELETON_ROWS = 8
private const val TOKENS_TAB = 0
private val TabLabels = listOf("Tokens", "NFTs")

/** The `Wallet` route: parses [address] and shows the wallet, or an invalid-address message. */
@Composable
fun WalletRoute(
    address: String,
    repository: HoldingsRepository,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(address) { WalletAddress.parse(address) }
    if (parsed is WalletAddressParseResult.Valid) {
        LoadedWalletRoute(parsed.address, repository, modifier)
    } else {
        Scaffold(modifier) { padding ->
            EmptyState(
                "That address looks invalid",
                "Check the address and search again.",
                Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun LoadedWalletRoute(
    address: WalletAddress,
    repository: HoldingsRepository,
    modifier: Modifier = Modifier,
    viewModel: WalletViewModel = viewModel(key = address.toString()) { WalletViewModel(address, repository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WalletScreen(
        state,
        viewModel::refresh,
        viewModel::retry,
        viewModel::retryLoadMore,
        viewModel::onItemShown,
        modifier,
    )
}

@Suppress("LongParameterList") // one callback per user action, like the design-system components
@Composable
internal fun WalletScreen(
    state: WalletUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onRetryLoadMore: () -> Unit,
    onItemAppear: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // shortcut: deprecated sync clipboard, ClipEntry has no common text factory; use LocalClipboard once it does
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(TOKENS_TAB) }
    Scaffold(
        modifier,
        snackbarHost = { ToastHost(snackbarHostState) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            WalletHeader(state) {
                scope.launch {
                    clipboard.setText(AnnotatedString(state.address))
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Address copied")
                }
            }
            UnderlineTabs(TabLabels, selectedTab, { selectedTab = it })
            if (selectedTab == TOKENS_TAB) {
                PullToRefreshBox(state.refreshing, onRefresh, Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        tokenItems(state.tokens, onRetry, onRetryLoadMore, onItemAppear)
                    }
                }
            } else {
                // placeholder until the NFTs tab lands (T15)
                EmptyState("NFTs", "NFTs are coming soon.")
            }
        }
    }
}

@Composable
private fun WalletHeader(
    state: WalletUiState,
    onCopy: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = PontusSpacing.l, vertical = PontusSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PontusSpacing.m),
    ) {
        Identicon(state.address)
        Column {
            AddressText(state.address, "Copy address", onCopy)
            val counts =
                listOfNotNull(
                    state.tokenCount?.let { count(it, "token") },
                    state.nftCount?.let { count(it, "NFT") },
                ).joinToString(" · ")
            if (counts.isNotEmpty()) {
                Text(
                    counts,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun count(
    value: Int,
    noun: String,
) = if (value == 1) "1 $noun" else "$value ${noun}s"

/** Toast look from the design system: centred short text on a raised surface. */
@Composable
private fun ToastHost(state: SnackbarHostState) {
    SnackbarHost(state) { data ->
        Snackbar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.small,
        ) { Text(data.visuals.message, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
    }
}

private fun LazyListScope.tokenItems(
    tokens: TokensUi,
    onRetry: () -> Unit,
    onRetryLoadMore: () -> Unit,
    onItemAppear: (Int) -> Unit,
) {
    when (tokens) {
        TokensUi.Loading -> {
            items(SKELETON_ROWS) { index ->
                SkeletonRow(if (index == 0) Modifier.semantics { contentDescription = "Loading" } else Modifier)
            }
        }

        TokensUi.Empty -> {
            item { EmptyState("No tokens", "This wallet does not hold any tokens yet.") }
        }

        is TokensUi.Failed -> {
            item { ErrorState("Could not load tokens", tokens.message, "Retry", onRetry) }
        }

        is TokensUi.Loaded -> {
            itemsIndexed(tokens.items) { index, token ->
                LaunchedEffect(index, tokens.loadingMore) { onItemAppear(index) }
                TokenRow(token.name, token.amount, token.fiat, token.imageUrl, token.chainId)
            }
            if (tokens.loadingMore) item { SkeletonRow() }
            if (tokens.loadMoreError != null) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = PontusSpacing.l),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(tokens.loadMoreError, style = MaterialTheme.typography.bodyMedium)
                        PontusTextButton("Retry", onRetryLoadMore)
                    }
                }
            }
        }
    }
}
