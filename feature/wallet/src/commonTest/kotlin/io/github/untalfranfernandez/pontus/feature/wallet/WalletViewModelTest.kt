package io.github.untalfranfernandez.pontus.feature.wallet

import io.github.untalfranfernandez.pontus.core.data.HoldingsRepository
import io.github.untalfranfernandez.pontus.core.data.InMemoryHoldingsCache
import io.github.untalfranfernandez.pontus.core.domain.Chain
import io.github.untalfranfernandez.pontus.core.domain.Chains
import io.github.untalfranfernandez.pontus.core.domain.EvmAddress
import io.github.untalfranfernandez.pontus.core.domain.FiatValue
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.domain.Nft
import io.github.untalfranfernandez.pontus.core.domain.Page
import io.github.untalfranfernandez.pontus.core.domain.PageCursor
import io.github.untalfranfernandez.pontus.core.domain.Token
import io.github.untalfranfernandez.pontus.core.domain.TokenAmount
import io.github.untalfranfernandez.pontus.core.domain.TokenStandard
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import io.github.untalfranfernandez.pontus.core.testing.runTestWithMain
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock

private val address = EvmAddress.of("0x14c8959F87ae2daef4161dBB667e4000244d9cCC")
private val nftContract = EvmAddress.of("0x0000000000000000000000000000000000000001")
private val cursor = PageCursor("page-2")
private const val PAGE = 100
private const val INVALID = "That address looks invalid"
private const val RATE_LIMITED = "Too many requests. Try again soon"

private fun token(symbol: String) =
    Token(
        chain = Chains.Ethereum,
        contract = null,
        name = "Name $symbol",
        symbol = symbol,
        amount = TokenAmount("934048806455946449", 18),
        fiatValue = FiatValue("1543.49697169", "USD"),
        imageUrl = null,
    )

private fun nft(
    chain: Chain,
    tokenId: String,
) = Nft(chain, nftContract, tokenId, null, "Collection", null, null, TokenAmount("1", 0), TokenStandard.Erc721, null)

private class FakeSource(
    private val tokensPage: suspend (PageCursor?) -> Page<Token> = { Page(emptyList(), null) },
    private val nftsPage: suspend (Chain) -> Page<Nft> = { Page(emptyList(), null) },
) : HoldingsSource {
    val tokensCalls = mutableListOf<PageCursor?>()

    override suspend fun tokens(
        address: WalletAddress,
        chains: Set<Chain>,
        cursor: PageCursor?,
    ): Page<Token> {
        tokensCalls += cursor
        return tokensPage(cursor)
    }

    override suspend fun nfts(
        address: WalletAddress,
        chain: Chain,
        cursor: PageCursor?,
    ): Page<Nft> = nftsPage(chain)
}

@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModelTest {
    private fun TestScope.viewModel(source: HoldingsSource): WalletViewModel {
        val repository =
            HoldingsRepository(source, InMemoryHoldingsCache(), Clock.System, StandardTestDispatcher(testScheduler))
        return WalletViewModel(address, repository).also { backgroundScope.launch { it.state.collect {} } }
    }

    private fun WalletViewModel.tokens() = state.value.tokens

    @Test
    fun showsLoadingUntilTokensLoadThenRowsInSourceOrder() =
        runTestWithMain {
            val gate = CompletableDeferred<Unit>()
            val source =
                FakeSource(tokensPage = {
                    gate.await()
                    Page(listOf(token("B"), token("A")), null)
                })
            val vm = viewModel(source)
            advanceUntilIdle()
            assertEquals(TokensUi.Loading, vm.tokens())
            gate.complete(Unit)
            advanceUntilIdle()
            val loaded = assertIs<TokensUi.Loaded>(vm.tokens())
            assertEquals(listOf("Name B", "Name A"), loaded.items.map { it.name })
            assertEquals("0.9340 B", loaded.items.first().amount)
            assertEquals("$1543.49", loaded.items.first().fiat)
        }

    private fun assertErrorMessage(
        error: HoldingsError,
        message: String,
    ) = runTestWithMain {
        val vm = viewModel(FakeSource(tokensPage = { throw error }))
        advanceUntilIdle()
        assertEquals(TokensUi.Failed(message), vm.tokens())
    }

    @Test
    fun invalidAddressShowsItsMessage() = assertErrorMessage(HoldingsError.InvalidAddress(), INVALID)

    @Test
    fun unauthorizedShowsItsMessage() = assertErrorMessage(HoldingsError.Unauthorized(), "Access denied")

    @Test
    fun rateLimitedShowsItsMessage() = assertErrorMessage(HoldingsError.RateLimited(), RATE_LIMITED)

    @Test
    fun networkShowsItsMessage() = assertErrorMessage(HoldingsError.Network(), "Connection problem")

    @Test
    fun serverShowsItsMessage() = assertErrorMessage(HoldingsError.Server(), "Server error. Try again")

    @Test
    fun unexpectedShowsItsMessage() = assertErrorMessage(HoldingsError.Unexpected(), "Something went wrong")

    @Test
    fun retryReloadsFailedTokens() =
        runTestWithMain {
            var fail = true
            val source =
                FakeSource(tokensPage = {
                    if (fail) throw HoldingsError.Network()
                    Page(listOf(token("A")), null)
                })
            val vm = viewModel(source)
            advanceUntilIdle()
            assertIs<TokensUi.Failed>(vm.tokens())
            fail = false
            vm.retry()
            advanceUntilIdle()
            assertIs<TokensUi.Loaded>(vm.tokens())
            assertEquals(2, source.tokensCalls.size)
        }

    @Test
    fun loadedWithNoTokensIsEmpty() =
        runTestWithMain {
            val vm = viewModel(FakeSource())
            advanceUntilIdle()
            assertEquals(TokensUi.Empty, vm.tokens())
            assertEquals(0, vm.state.value.tokenCount)
        }

    @Test
    fun countsAppearOnlyOnceTheirSectionLoaded() =
        runTestWithMain {
            val gate = CompletableDeferred<Unit>()
            val source =
                FakeSource(
                    tokensPage = { Page(listOf(token("A"), token("B")), null) },
                    nftsPage = { chain ->
                        when (chain) {
                            Chains.Polygon -> {
                                throw HoldingsError.Server()
                            }

                            Chains.Ethereum -> {
                                Page(listOf(nft(chain, "1"), nft(chain, "2")), null)
                            }

                            Chains.Base -> {
                                Page(listOf(nft(chain, "3")), null)
                            }

                            else -> {
                                gate.await()
                                Page(emptyList(), null)
                            }
                        }
                    },
                )
            val vm = viewModel(source)
            advanceUntilIdle()
            assertEquals(2, vm.state.value.tokenCount)
            // Arbitrum and Optimism are still loading and Polygon failed: only loaded chains count
            assertEquals(3, vm.state.value.nftCount)
            assertEquals(address.value, vm.state.value.address)
        }

    @Test
    fun countsAreNullBeforeAnythingLoaded() =
        runTestWithMain {
            val gate = CompletableDeferred<Unit>()
            val vm =
                viewModel(
                    FakeSource(
                        tokensPage = {
                            gate.await()
                            Page(emptyList(), null)
                        },
                        nftsPage = {
                            gate.await()
                            Page(emptyList(), null)
                        },
                    ),
                )
            advanceUntilIdle()
            assertNull(vm.state.value.tokenCount)
            assertNull(vm.state.value.nftCount)
        }

    private fun pagedSource(
        gate: CompletableDeferred<Unit>? = null,
        secondPage: suspend () -> Page<Token>,
    ) = FakeSource(tokensPage = { c ->
        if (c == null) {
            Page(List(PAGE) { token("T$it") }, cursor)
        } else {
            gate?.await()
            secondPage()
        }
    })

    @Test
    fun onItemShownNearTheEndLoadsOnePageEvenWhenRepeated() =
        runTestWithMain {
            val gate = CompletableDeferred<Unit>()
            val source = pagedSource(gate) { Page(listOf(token("X")), null) }
            val vm = viewModel(source)
            advanceUntilIdle()
            vm.onItemShown(PAGE - LOAD_MORE_THRESHOLD - 1)
            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)
            repeat(3) { vm.onItemShown(PAGE - 1) }
            advanceUntilIdle()
            assertEquals(listOf(null, cursor), source.tokensCalls)
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(PAGE + 1, assertIs<TokensUi.Loaded>(vm.tokens()).items.size)
        }

    @Test
    fun onItemShownFarFromTheEndDoesNotLoadMore() =
        runTestWithMain {
            val source = pagedSource { Page(emptyList(), null) }
            val vm = viewModel(source)
            advanceUntilIdle()
            vm.onItemShown(0)
            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)
        }

    @Test
    fun loadMoreFailureKeepsListAndRetryLoadsThePage() =
        runTestWithMain {
            var fail = true
            val source =
                pagedSource {
                    if (fail) throw HoldingsError.Network()
                    Page(listOf(token("X")), null)
                }
            val vm = viewModel(source)
            advanceUntilIdle()
            vm.onItemShown(PAGE - 1)
            advanceUntilIdle()
            val failed = assertIs<TokensUi.Loaded>(vm.tokens())
            assertEquals(PAGE, failed.items.size)
            assertEquals("Connection problem", failed.loadMoreError)
            // while the footer shows an error, scrolling does not retry on its own
            vm.onItemShown(PAGE - 1)
            advanceUntilIdle()
            assertEquals(2, source.tokensCalls.size)
            fail = false
            vm.retryLoadMore()
            advanceUntilIdle()
            val loaded = assertIs<TokensUi.Loaded>(vm.tokens())
            assertEquals(PAGE + 1, loaded.items.size)
            assertNull(loaded.loadMoreError)
        }

    @Test
    fun refreshFollowsRefreshingAndAFailedRefreshKeepsTheList() =
        runTestWithMain {
            var calls = 0
            val gate = CompletableDeferred<Unit>()
            val source =
                FakeSource(tokensPage = {
                    if (++calls == 1) {
                        Page(listOf(token("A")), null)
                    } else {
                        gate.await()
                        throw HoldingsError.Network()
                    }
                })
            val vm = viewModel(source)
            advanceUntilIdle()
            assertEquals(false, vm.state.value.refreshing)
            vm.refresh()
            advanceUntilIdle()
            assertEquals(true, vm.state.value.refreshing)
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(false, vm.state.value.refreshing)
            assertEquals(1, assertIs<TokensUi.Loaded>(vm.tokens()).items.size)
        }

    @Test
    fun refreshFromFailedReportsRefreshingUntilTheLoadSettles() =
        runTestWithMain {
            var calls = 0
            val gate = CompletableDeferred<Unit>()
            val source =
                FakeSource(tokensPage = {
                    if (++calls == 1) throw HoldingsError.Network()
                    gate.await()
                    Page(listOf(token("A")), null)
                })
            val vm = viewModel(source)
            advanceUntilIdle()
            assertIs<TokensUi.Failed>(vm.tokens())
            assertEquals(false, vm.state.value.refreshing)
            vm.refresh()
            advanceUntilIdle()
            assertEquals(true, vm.state.value.refreshing)
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(false, vm.state.value.refreshing)
            assertIs<TokensUi.Loaded>(vm.tokens())
        }

    @Test
    fun refreshWithAnInstantSourceEndsNotRefreshing() =
        runTestWithMain {
            val vm = viewModel(FakeSource(tokensPage = { Page(listOf(token("A")), null) }))
            advanceUntilIdle()
            vm.refresh()
            advanceUntilIdle()
            assertEquals(false, vm.state.value.refreshing)
        }

    @Test
    fun onItemShownWhileLoadingMoreDoesNotLoadAnotherPage() =
        runTestWithMain {
            val gate = CompletableDeferred<Unit>()
            val source =
                FakeSource(tokensPage = { c ->
                    if (c != null) gate.await()
                    Page(List(PAGE) { token("T$it") }, PageCursor("after-${c?.value}"))
                })
            val vm = viewModel(source)
            advanceUntilIdle()
            vm.onItemShown(PAGE - 1)
            advanceUntilIdle()
            gate.complete(Unit)
            // what the re-fired scroll effect does while the view model's copy is still stale
            vm.onItemShown(PAGE - 1)
            advanceUntilIdle()
            assertEquals(2, source.tokensCalls.size)
        }
}
