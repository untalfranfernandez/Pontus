package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import io.github.untalfranfernandez.pontus.core.data.HoldingsRepository
import io.github.untalfranfernandez.pontus.core.data.InMemoryHoldingsCache
import io.github.untalfranfernandez.pontus.core.designsystem.PontusTheme
import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import io.github.untalfranfernandez.pontus.vendor.opensea.openSeaFixtureModule
import kotlinx.coroutines.Dispatchers
import org.junit.runner.RunWith
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.time.Clock

private const val WAIT_MILLIS = 20_000L

/** The wallet screen over the fixture engine (ADR-0003): recorded wallets, no network. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h900dp")
class WalletFixtureAndroidTest {
    private fun ComposeUiTest.showWallet(address: String) {
        val source = koinApplication { modules(openSeaFixtureModule()) }.koin.get<HoldingsSource>()
        val repository = HoldingsRepository(source, InMemoryHoldingsCache(), Clock.System, Dispatchers.Default)
        setContent { PontusTheme { WalletRoute(address, repository) } }
    }

    @Test
    fun smallWalletShowsOneEthRow() =
        runComposeUiTest {
            showWallet(SampleWallets.SmallWallet.address.value)
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), WAIT_MILLIS)
            onNodeWithText("Ethereum").assertExists()
            waitUntilExactlyOneExists(hasText("1 token", substring = true), WAIT_MILLIS)
        }

    @Test
    fun emptyWalletShowsTheEmptyState() =
        runComposeUiTest {
            showWallet(SampleWallets.EmptyWallet.address.value)
            waitUntilExactlyOneExists(hasText("No tokens"), WAIT_MILLIS)
        }

    @Test
    fun vitalikShowsAHundredRowsThenScrollingToTheEndLoadsMore() =
        runComposeUiTest {
            showWallet(SampleWallets.NftCollector.address.value)
            waitUntilExactlyOneExists(hasText("100 tokens", substring = true), WAIT_MILLIS)
            onNode(hasScrollAction()).performScrollToIndex(99)
            val hundred = hasText("100 tokens", substring = true)
            waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(hundred).fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun copyingShowsTheToast() =
        runComposeUiTest {
            showWallet(SampleWallets.SmallWallet.address.value)
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), WAIT_MILLIS)
            onNodeWithContentDescription("Copy address").performClick()
            waitUntilExactlyOneExists(hasText("Address copied"), WAIT_MILLIS)
        }

    @Test
    fun invalidAddressShowsItsMessage() =
        runComposeUiTest {
            showWallet("not-an-address")
            onNodeWithText("That address looks invalid").assertExists()
        }
}
