package io.github.untalfranfernandez.pontus

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import kotlinx.serialization.PolymorphicSerializer
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private const val SEARCH_TITLE = "Look up a wallet"

@OptIn(ExperimentalTestApi::class)
class NavigationTest {
    @BeforeTest
    fun startGraph() = initKoin()

    @AfterTest
    fun stopGraph() = stopKoin()

    @Test
    fun fixtureGraphShowsFixtureMarker() =
        runComposeUiTest {
            stopKoin()
            initKoin(Vendor.Fixture)
            setContent { App() }
            onNodeWithTag("fixtureMarker").assertExists()
        }

    @Test
    fun liveGraphHasNoFixtureMarker() =
        runComposeUiTest {
            setContent { App() }
            onNodeWithTag("fixtureMarker").assertDoesNotExist()
        }

    @Test
    fun searchToWalletToNftDetailAndBackTwiceReturnsToSearch() =
        runComposeUiTest {
            stopKoin()
            initKoin(Vendor.Fixture)
            lateinit var backStack: NavBackStack<NavKey>
            setContent {
                backStack = rememberNavBackStack(routesSavedStateConfiguration, Search)
                PontusNavHost(backStack)
            }
            onNodeWithText(SEARCH_TITLE).assertExists()
            onNodeWithText("Small wallet").performClick()
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), timeoutMillis = 10_000)
            runOnIdle { backStack.add(NftDetail("ethereum", "0x0", "1")) }
            onNodeWithText("NFT ethereum/0x0/1").assertExists()
            onNodeWithText("Back").performClick()
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), timeoutMillis = 10_000)
            runOnIdle { backStack.popUnlessRoot() }
            onNodeWithText(SEARCH_TITLE).assertExists()
        }

    @Test
    fun walletRouteShowsTheWalletScreenForItsAddress() =
        runComposeUiTest {
            stopKoin()
            initKoin(Vendor.Fixture)
            setContent {
                val wallet = Wallet(SampleWallets.SmallWallet.address.value)
                PontusNavHost(rememberNavBackStack(routesSavedStateConfiguration, wallet))
            }
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), timeoutMillis = 10_000)
            onNodeWithText("NFTs").assertExists()
        }

    @Test
    fun pushingTheWalletAlreadyOnTopIsIgnoredButAnotherVisitAfterBackWorks() {
        val backStack = NavBackStack<NavKey>(Search)
        backStack.pushUnlessOnTop(Wallet("0xaaa"))
        backStack.pushUnlessOnTop(Wallet("0xaaa"))
        assertEquals(listOf<NavKey>(Search, Wallet("0xaaa")), backStack.toList())
        backStack.popUnlessRoot()
        backStack.pushUnlessOnTop(Wallet("0xaaa"))
        assertEquals(listOf<NavKey>(Search, Wallet("0xaaa")), backStack.toList())
    }

    @Test
    fun backOnRootKeepsSearch() =
        runComposeUiTest {
            lateinit var backStack: NavBackStack<NavKey>
            setContent {
                backStack = rememberNavBackStack(routesSavedStateConfiguration, Search)
                PontusNavHost(backStack)
            }
            runOnIdle { backStack.popUnlessRoot() }
            onNodeWithText(SEARCH_TITLE).assertExists()
            runOnIdle { assertEquals(listOf<NavKey>(Search), backStack.toList()) }
        }

    @Test
    fun systemBackEventFromGestureInputPopsToSearch() =
        runComposeUiTest {
            stopKoin()
            initKoin(Vendor.Fixture)
            // Drives the same path the iOS edge-pan recognizer uses: a NavigationEventInput
            // dispatching back-completed into the dispatcher NavDisplay registered its handler on.
            val dispatcher = NavigationEventDispatcher()
            val owner =
                object : NavigationEventDispatcherOwner {
                    override val navigationEventDispatcher = dispatcher
                }
            val input =
                object : NavigationEventInput() {
                    fun backCompleted() = dispatchOnBackCompleted()
                }
            dispatcher.addInput(input)
            lateinit var backStack: NavBackStack<NavKey>
            setContent {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                    backStack = rememberNavBackStack(routesSavedStateConfiguration, Search)
                    PontusNavHost(backStack)
                }
            }
            onNodeWithText("Small wallet").performClick()
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), timeoutMillis = 10_000)
            runOnIdle { input.backCompleted() }
            waitForIdle()
            onNodeWithText(SEARCH_TITLE).assertExists()
            runOnIdle { assertEquals(listOf<NavKey>(Search), backStack.toList()) }
        }

    @Test
    fun backStackSurvivesSaveAndRestoreWithEveryRoute() {
        // StateRestorationTester is not implemented on iOS, so round-trip through the same
        // serializer rememberNavBackStack uses.
        val routes = listOf(Search, Wallet("0xabc"), NftDetail("base", "0xdef", "42"))
        val serializer = NavBackStackSerializer(PolymorphicSerializer(NavKey::class))
        val saved =
            encodeToSavedState(
                serializer,
                NavBackStack<NavKey>(*routes.toTypedArray()),
                routesSavedStateConfiguration,
            )
        val restored = decodeFromSavedState(serializer, saved, routesSavedStateConfiguration)
        assertEquals(routes, restored.toList())
    }

    @Test
    fun twoNftDetailEntriesGetDistinctViewModels() =
        runComposeUiTest {
            lateinit var backStack: NavBackStack<NavKey>
            setContent {
                backStack = rememberNavBackStack(routesSavedStateConfiguration, Search)
                PontusNavHost(backStack)
            }
            runOnIdle { backStack.add(NftDetail("base", "0xaaa", "1")) }
            waitForIdle()
            val first = viewModelText()
            runOnIdle { backStack.add(NftDetail("base", "0xbbb", "2")) }
            waitForIdle()
            assertNotEquals(first, viewModelText())
        }

    @Test
    fun poppingBackToAWalletKeepsItsOwnContent() =
        runComposeUiTest {
            stopKoin()
            initKoin(Vendor.Fixture)
            lateinit var backStack: NavBackStack<NavKey>
            setContent {
                backStack =
                    rememberNavBackStack(routesSavedStateConfiguration, Wallet(SampleWallets.SmallWallet.address.value))
                PontusNavHost(backStack)
            }
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), timeoutMillis = 10_000)
            runOnIdle { backStack.add(Wallet(SampleWallets.EmptyWallet.address.value)) }
            waitUntilExactlyOneExists(hasText("No tokens"), timeoutMillis = 10_000)
            runOnIdle { backStack.popUnlessRoot() }
            waitUntilExactlyOneExists(hasText("0.9340 ETH"), timeoutMillis = 10_000)
        }

    private fun androidx.compose.ui.test.ComposeUiTest.viewModelText(): String =
        onNodeWithTag("viewModelId")
            .fetchSemanticsNode()
            .config
            .first { it.key.name == "Text" }
            .value
            .toString()
}
