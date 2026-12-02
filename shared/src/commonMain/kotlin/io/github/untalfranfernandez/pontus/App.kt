package io.github.untalfranfernandez.pontus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.untalfranfernandez.pontus.core.designsystem.PontusTheme
import io.github.untalfranfernandez.pontus.feature.search.SearchScreen
import io.github.untalfranfernandez.pontus.feature.search.SearchViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App(modifier: Modifier = Modifier) {
    PontusTheme {
        Box(modifier) {
            PontusNavHost(rememberNavBackStack(routesSavedStateConfiguration, Search))
            if (koinInject<Vendor>() == Vendor.Fixture) {
                Surface(
                    Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(8.dp)
                        .testTag("fixtureMarker"),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Text("Fixture data", Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
    }
}

/** Pops the top route; the root route is never popped, so the back stack never empties. */
fun NavBackStack<NavKey>.popUnlessRoot() {
    if (size > 1) removeLastOrNull()
}

/** Ignores a repeated push of the route already on top (double tap); going back and visiting again still works. */
fun NavBackStack<NavKey>.pushUnlessOnTop(route: NavKey) {
    if (lastOrNull() != route) add(route)
}

@Composable
fun PontusNavHost(backStack: NavBackStack<NavKey>) {
    NavDisplay(
        backStack = backStack,
        onBack = backStack::popUnlessRoot,
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<Search> {
                    val viewModel = koinViewModel<SearchViewModel>()
                    SearchScreen(onNavigate = { backStack.pushUnlessOnTop(Wallet(it)) }, viewModel = viewModel)
                }
                entry<Wallet> { route ->
                    val viewModel = koinViewModel<WalletViewModel>()
                    PlaceholderScreen("Wallet ${route.address}", viewModel, "Open NFT", backStack::popUnlessRoot) {
                        backStack.add(NftDetail("ethereum", "0x0", "1"))
                    }
                }
                entry<NftDetail> { route ->
                    val viewModel = koinViewModel<NftDetailViewModel>()
                    PlaceholderScreen(
                        "NFT ${route.chain}/${route.contract}/${route.tokenId}",
                        viewModel,
                        null,
                        backStack::popUnlessRoot,
                        null,
                    )
                }
            },
    )
}

@Composable
private fun PlaceholderScreen(
    title: String,
    viewModel: PlaceholderViewModel,
    forwardLabel: String?,
    onBack: (() -> Unit)?,
    onForward: (() -> Unit)?,
) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(title)
            Text(viewModel.platform.name)
            Text("ViewModel ${viewModel.instanceId}", Modifier.testTag("viewModelId"))
            if (onBack != null) Button(onClick = onBack) { Text("Back") }
            if (forwardLabel != null && onForward != null) Button(onClick = onForward) { Text(forwardLabel) }
        }
    }
}
