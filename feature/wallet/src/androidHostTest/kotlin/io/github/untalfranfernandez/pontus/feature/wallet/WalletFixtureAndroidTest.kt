package io.github.untalfranfernandez.pontus.feature.wallet

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.text.AnnotatedString
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

private const val WAIT_MILLIS = 20_000L

/** The wallet screen over the fixture engine (ADR-0003): recorded wallets, no network. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h900dp")
class WalletFixtureAndroidTest {
    private val twoHundredOrMoreTokens =
        SemanticsMatcher("shows 200+ tokens") { node ->
            val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty()
            texts.any { Regex("^[2-9]\\d\\d tokens").containsMatchIn(it.text) }
        }

    private class FakeClipboard : ClipboardManager {
        var copied: AnnotatedString? = null

        override fun getText() = copied

        override fun setText(annotatedString: AnnotatedString) {
            copied = annotatedString
        }
    }

    // fixture rows carry real image URLs: answer them locally so the test needs no network
    private val offlineImages =
        Interceptor { chain -> SuccessResult(ColorImage(), chain.request, DataSource.MEMORY) }

    private fun ComposeUiTest.showWallet(
        address: String,
        clipboard: ClipboardManager = FakeClipboard(),
    ) {
        val source = koinApplication { modules(openSeaFixtureModule()) }.koin.get<HoldingsSource>()
        val repository = HoldingsRepository(source, InMemoryHoldingsCache(), Clock.System, Dispatchers.Default)
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(RuntimeEnvironment.getApplication()).components { add(offlineImages) }.build(),
        )
        setContent {
            @Suppress("DEPRECATION")
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                PontusTheme { WalletRoute(address, repository) }
            }
        }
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
            // instant fixture pages can race a second load-more in, so accept 200 or more
            waitUntilExactlyOneExists(twoHundredOrMoreTokens, WAIT_MILLIS)
        }

    @Test
    fun copyingShowsTheToast() =
        runComposeUiTest {
            val clipboard = FakeClipboard()
            showWallet(SampleWallets.SmallWallet.address.value, clipboard)
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), WAIT_MILLIS)
            onNodeWithContentDescription("Copy address").performClick()
            waitUntilExactlyOneExists(hasText("Address copied"), WAIT_MILLIS)
            assertEquals(SampleWallets.SmallWallet.address.value, clipboard.copied?.text)
        }

    @Test
    fun invalidAddressShowsItsMessage() =
        runComposeUiTest {
            showWallet("not-an-address")
            onNodeWithText("That address looks invalid").assertExists()
        }
}
