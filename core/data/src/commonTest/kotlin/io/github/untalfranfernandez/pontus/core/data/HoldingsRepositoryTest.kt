package io.github.untalfranfernandez.pontus.core.data

import io.github.untalfranfernandez.pontus.core.domain.Chain
import io.github.untalfranfernandez.pontus.core.domain.Chains
import io.github.untalfranfernandez.pontus.core.domain.EvmAddress
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.domain.Nft
import io.github.untalfranfernandez.pontus.core.domain.Page
import io.github.untalfranfernandez.pontus.core.domain.PageCursor
import io.github.untalfranfernandez.pontus.core.domain.Token
import io.github.untalfranfernandez.pontus.core.domain.TokenAmount
import io.github.untalfranfernandez.pontus.core.domain.TokenStandard
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private val address = EvmAddress.of("0x14c8959F87ae2daef4161dBB667e4000244d9cCC")
private val nftContract = EvmAddress.of("0x0000000000000000000000000000000000000001")

private fun token(symbol: String): Token =
    Token(
        chain = Chains.Ethereum,
        contract = null,
        name = symbol,
        symbol = symbol,
        amount = TokenAmount("1", 18),
        fiatValue = null,
        imageUrl = null,
    )

private fun nft(
    chain: Chain,
    tokenId: String,
): Nft =
    Nft(
        chain = chain,
        contract = nftContract,
        tokenId = tokenId,
        name = null,
        collection = "Collection",
        imageUrl = null,
        animationUrl = null,
        quantity = TokenAmount("1", 0),
        standard = TokenStandard.Erc721,
        description = null,
    )

private class FakeSource(
    private val tokensPage: suspend (PageCursor?) -> Page<Token> = { Page(emptyList(), null) },
    private val nftsPage: suspend (Chain, PageCursor?) -> Page<Nft> = { _, _ -> Page(emptyList(), null) },
) : HoldingsSource {
    val tokensCalls = mutableListOf<PageCursor?>()
    val nftCalls = mutableListOf<Pair<Chain, PageCursor?>>()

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
    ): Page<Nft> {
        nftCalls += chain to cursor
        return nftsPage(chain, cursor)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass") // one scenario list per interaction; the shared fake is not worth scattering
class HoldingsRepositoryTest {
    private fun TestScope.repository(source: HoldingsSource): HoldingsRepository =
        HoldingsRepository(
            source = source,
            cache = InMemoryHoldingsCache(),
            clock =
                object : Clock {
                    override fun now(): Instant = Instant.fromEpochMilliseconds(testScheduler.currentTime)
                },
            dispatcher = StandardTestDispatcher(testScheduler),
        )

    /** Collects [repo] into [states] until the returned job is cancelled. */
    private fun TestScope.startCollecting(
        repo: HoldingsRepository,
        states: MutableList<HoldingsState>,
    ): Job = launch { repo.holdings(address).collect { states += it } }

    @Test
    fun twoCollectorsShareOneTokenCallAndOneNftCallPerChain() =
        runTest {
            val source = FakeSource(tokensPage = { Page(listOf(token("A")), null) })
            val repo = repository(source)
            val statesA = mutableListOf<HoldingsState>()
            val statesB = mutableListOf<HoldingsState>()

            val first = startCollecting(repo, statesA)
            val second = startCollecting(repo, statesB)
            advanceUntilIdle()

            assertEquals(1, source.tokensCalls.size)
            assertEquals(Chains.all, source.nftCalls.map { it.first })
            assertEquals(SectionState.Loaded(listOf(token("A")), null), statesA.last().tokens)
            assertEquals(statesA.last().nfts, statesB.last().nfts)

            first.cancel()
            second.cancel()
        }

    @Test
    fun readWithinTtlMakesNoSourceCall() =
        runTest {
            val source = FakeSource(tokensPage = { Page(listOf(token("A")), null) })
            val repo = repository(source)
            val first = startCollecting(repo, mutableListOf())
            advanceUntilIdle()

            first.cancel()
            advanceUntilIdle()

            advanceTimeBy(30_000)
            val states = mutableListOf<HoldingsState>()
            val second = startCollecting(repo, states)
            advanceUntilIdle()

            assertEquals(1, source.tokensCalls.size)
            assertEquals(Chains.all.size, source.nftCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("A")), null), states.last().tokens)

            second.cancel()
        }

    @Test
    fun readAfterTtlShowsStaleItemsThenTheFreshValue() =
        runTest {
            var page = Page(listOf(token("A")), null)
            // a real source suspends here; without the hop StateFlow conflates the refreshing state away
            val source =
                FakeSource(tokensPage = {
                    yield()
                    page
                })
            val repo = repository(source)
            val first = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            first.cancel()
            advanceUntilIdle()

            advanceTimeBy(61_000)
            page = Page(listOf(token("B")), null)
            val states = mutableListOf<HoldingsState>()
            val second = startCollecting(repo, states)
            advanceUntilIdle()

            assertEquals(2, source.tokensCalls.size)
            assertTrue(
                states.any { it.tokens == SectionState.Loaded(listOf(token("A")), null, refreshing = true) },
                "expected a stale-while-revalidate state first, got $states",
            )
            assertEquals(SectionState.Loaded(listOf(token("B")), null), states.last().tokens)

            second.cancel()
        }

    @Test
    fun aSecondCollectorJoinsThePagesAlreadyLoaded() =
        runTest {
            val source =
                FakeSource(
                    tokensPage = { cursor ->
                        if (cursor == null) {
                            Page(listOf(token("A")), PageCursor("c1"))
                        } else {
                            Page(listOf(token("B")), null)
                        }
                    },
                )
            val repo = repository(source)
            val first = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            repo.loadMoreTokens(address)
            advanceUntilIdle()

            val states = mutableListOf<HoldingsState>()
            val second = startCollecting(repo, states)
            advanceUntilIdle()

            assertEquals(2, source.tokensCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("A"), token("B")), null), states.last().tokens)

            first.cancel()
            second.cancel()
        }

    @Test
    fun aNewCollectorAfterTheLastOneLeftSeesTheAppendedPages() =
        runTest {
            val source =
                FakeSource(
                    tokensPage = { cursor ->
                        if (cursor == null) {
                            Page(listOf(token("A")), PageCursor("c1"))
                        } else {
                            Page(listOf(token("B")), PageCursor("c2"))
                        }
                    },
                )
            val repo = repository(source)
            val first = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            repo.loadMoreTokens(address)
            advanceUntilIdle()
            first.cancel()
            advanceUntilIdle()

            val states = mutableListOf<HoldingsState>()
            val second = startCollecting(repo, states)
            advanceUntilIdle()

            assertEquals(2, source.tokensCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("A"), token("B")), PageCursor("c2")), states.last().tokens)

            second.cancel()
        }

    @Test
    fun refreshBypassesTheCache() =
        runTest {
            var page = Page(listOf(token("A")), null)
            val source = FakeSource(tokensPage = { page })
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)

            page = Page(listOf(token("B")), null)
            repo.refresh(address)
            advanceUntilIdle()

            assertEquals(2, source.tokensCalls.size)
            assertEquals(Chains.all.size * 2, source.nftCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("B")), null), states.last().tokens)

            job.cancel()
        }

    @Test
    fun aCollectorAfterRefreshReadsTheRefreshedValueFromCache() =
        runTest {
            var page = Page(listOf(token("A")), null)
            val source = FakeSource(tokensPage = { page })
            val repo = repository(source)
            val first = startCollecting(repo, mutableListOf())
            advanceUntilIdle()

            page = Page(listOf(token("B")), null)
            repo.refresh(address)
            advanceUntilIdle()
            first.cancel()
            advanceUntilIdle()

            val states = mutableListOf<HoldingsState>()
            val second = startCollecting(repo, states)
            advanceUntilIdle()

            assertEquals(2, source.tokensCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("B")), null), states.last().tokens)

            second.cancel()
        }

    @Test
    fun oneFailingChainDoesNotStopTheOthersAndRetryOnlyRefetchesIt() =
        runTest {
            val source =
                FakeSource(
                    nftsPage = { chain, _ ->
                        if (chain == Chains.Base) throw HoldingsError.Server() else Page(listOf(nft(chain, "1")), null)
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()

            val nfts = states.last().nfts
            assertIs<SectionState.Failed>(nfts[Chains.Base])
            assertEquals(setOf(Chains.Base), nfts.filterValues { it is SectionState.Failed }.keys)
            assertEquals(Chains.all.size, source.nftCalls.size)

            repo.retry(address, Chains.Base)
            advanceUntilIdle()

            assertEquals(2, source.nftCalls.count { it.first == Chains.Base })
            assertEquals(Chains.all.size + 1, source.nftCalls.size)
            assertIs<SectionState.Failed>(states.last().nfts[Chains.Base])

            job.cancel()
        }

    @Test
    fun aChainThatThrowsSomethingOtherThanAHoldingsErrorFailsThatSectionAsUnexpected() =
        runTest {
            val source =
                FakeSource(
                    nftsPage = { chain, _ ->
                        if (chain == Chains.Base) error("adapter bug")
                        Page(listOf(nft(chain, "1")), null)
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()

            val nfts = states.last().nfts
            val failed = assertIs<SectionState.Failed>(nfts[Chains.Base])
            assertIs<HoldingsError.Unexpected>(failed.error)
            assertEquals(
                Chains.all.filter { it != Chains.Base }.toSet(),
                nfts.filterValues { it is SectionState.Loaded }.keys,
            )
            assertIs<SectionState.Loaded<Token>>(states.last().tokens)

            job.cancel()
        }

    @Test
    fun retryTokensRefetchesOnlyTheTokens() =
        runTest {
            var failing = true
            val source =
                FakeSource(
                    tokensPage = { if (failing) throw HoldingsError.Network() else Page(listOf(token("A")), null) },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()
            assertIs<SectionState.Failed>(states.last().tokens)

            failing = false
            repo.retryTokens(address)
            advanceUntilIdle()

            assertEquals(2, source.tokensCalls.size)
            assertEquals(Chains.all.size, source.nftCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("A")), null), states.last().tokens)

            job.cancel()
        }

    @Test
    fun loadMoreAppendsTheNextPage() =
        runTest {
            val source =
                FakeSource(
                    tokensPage = { cursor ->
                        if (cursor == null) {
                            Page(listOf(token("A")), PageCursor("c1"))
                        } else {
                            Page(listOf(token("B")), null)
                        }
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()

            repo.loadMoreTokens(address)
            advanceUntilIdle()

            assertEquals(listOf(null, PageCursor("c1")), source.tokensCalls)
            assertEquals(SectionState.Loaded(listOf(token("A"), token("B")), null), states.last().tokens)

            job.cancel()
        }

    @Test
    fun loadMoreOnAChainAppendsTheNextNftPage() =
        runTest {
            val source =
                FakeSource(
                    nftsPage = { chain, cursor ->
                        if (cursor == null) {
                            Page(listOf(nft(chain, "1")), PageCursor("c1"))
                        } else {
                            Page(listOf(nft(chain, "2")), null)
                        }
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()

            repo.loadMore(address, Chains.Ethereum)
            advanceUntilIdle()

            assertEquals(
                listOf(null, PageCursor("c1")),
                source.nftCalls.filter { it.first == Chains.Ethereum }.map { it.second },
            )
            assertEquals(
                SectionState.Loaded(listOf(nft(Chains.Ethereum, "1"), nft(Chains.Ethereum, "2")), null),
                states.last().nfts[Chains.Ethereum],
            )

            job.cancel()
        }

    @Test
    fun aPageThatArrivesAfterPageOneWasReplacedIsDropped() =
        runTest {
            val pageOneGate = CompletableDeferred<Unit>()
            val cursorGate = CompletableDeferred<Unit>()
            var pageOnes = 0
            var cursorCancelled = false
            val source =
                FakeSource(
                    tokensPage = { cursor ->
                        when {
                            cursor == null && pageOnes++ == 0 -> {
                                Page(listOf(token("A")), PageCursor("c1"))
                            }

                            cursor == null -> {
                                pageOneGate.await()
                                Page(listOf(token("C")), PageCursor("c2"))
                            }

                            else -> {
                                try {
                                    cursorGate.await()
                                } catch (e: CancellationException) {
                                    cursorCancelled = true
                                    throw e
                                }
                                Page(listOf(token("B")), null)
                            }
                        }
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()
            assertEquals(SectionState.Loaded(listOf(token("A")), PageCursor("c1")), states.last().tokens)

            repo.refresh(address)
            advanceUntilIdle()
            repo.loadMoreTokens(address)
            advanceUntilIdle()

            pageOneGate.complete(Unit)
            advanceUntilIdle()
            assertTrue(cursorCancelled, "page 1 completion left the cursor call running")
            cursorGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(SectionState.Loaded(listOf(token("C")), PageCursor("c2")), states.last().tokens)

            job.cancel()
        }

    @Test
    fun anNftPageThatArrivesAfterPageOneWasReplacedIsDropped() =
        runTest {
            val pageOneGate = CompletableDeferred<Unit>()
            val cursorGate = CompletableDeferred<Unit>()
            var pageOnes = 0
            var cursorCancelled = false
            val source =
                FakeSource(
                    nftsPage = { chain, cursor ->
                        if (chain != Chains.Ethereum) {
                            Page(emptyList(), null)
                        } else {
                            when {
                                cursor == null && pageOnes++ == 0 -> {
                                    Page(listOf(nft(chain, "1")), PageCursor("c1"))
                                }

                                cursor == null -> {
                                    pageOneGate.await()
                                    Page(listOf(nft(chain, "3")), PageCursor("c3"))
                                }

                                else -> {
                                    try {
                                        cursorGate.await()
                                    } catch (e: CancellationException) {
                                        cursorCancelled = true
                                        throw e
                                    }
                                    Page(listOf(nft(chain, "2")), null)
                                }
                            }
                        }
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()
            assertEquals(
                SectionState.Loaded(listOf(nft(Chains.Ethereum, "1")), PageCursor("c1")),
                states.last().nfts[Chains.Ethereum],
            )

            repo.refresh(address)
            advanceUntilIdle()
            repo.loadMore(address, Chains.Ethereum)
            advanceUntilIdle()

            pageOneGate.complete(Unit)
            advanceUntilIdle()
            assertTrue(cursorCancelled, "page 1 completion left the cursor call running")
            cursorGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(
                SectionState.Loaded(listOf(nft(Chains.Ethereum, "3")), PageCursor("c3")),
                states.last().nfts[Chains.Ethereum],
            )

            job.cancel()
        }

    @Test
    fun aFailedLoadMoreKeepsTheItemsAndReportsTheError() =
        runTest {
            val source =
                FakeSource(
                    tokensPage = { cursor ->
                        if (cursor == null) {
                            Page(listOf(token("A")), PageCursor("c1"))
                        } else {
                            throw HoldingsError.Network()
                        }
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()

            repo.loadMoreTokens(address)
            advanceUntilIdle()

            val tokens = assertIs<SectionState.Loaded<Token>>(states.last().tokens)
            assertEquals(listOf(token("A")), tokens.items)
            assertEquals(PageCursor("c1"), tokens.next)
            assertFalse(tokens.loadingMore)
            assertIs<HoldingsError.Network>(tokens.loadMoreError)

            job.cancel()
        }

    @Test
    fun loadMoreMakesNoCallWhenThereIsNoNextPage() =
        runTest {
            val source = FakeSource(tokensPage = { Page(listOf(token("A")), null) })
            val repo = repository(source)
            val job = startCollecting(repo, mutableListOf())
            advanceUntilIdle()

            repo.loadMoreTokens(address)
            advanceUntilIdle()

            assertEquals(1, source.tokensCalls.size)

            job.cancel()
        }

    @Test
    fun nftsAreRevalidatedOnlyAfterTheirOwnTtl() =
        runTest {
            val source = FakeSource(nftsPage = { chain, _ -> Page(listOf(nft(chain, "1")), null) })
            val repo = repository(source)
            val first = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            assertEquals(Chains.all.size, source.nftCalls.size)
            first.cancel()
            advanceUntilIdle()

            advanceTimeBy(61_000)
            val second = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            assertEquals(Chains.all.size, source.nftCalls.size)
            second.cancel()
            advanceUntilIdle()

            advanceTimeBy(240_000)
            val third = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            assertEquals(Chains.all.size * 2, source.nftCalls.size)

            third.cancel()
        }

    @Test
    fun aFailedRefreshKeepsTheStaleItems() =
        runTest {
            var failing = false
            // a real source suspends here; without the hop StateFlow conflates the refreshing state away
            val source =
                FakeSource(
                    tokensPage = {
                        yield()
                        if (failing) throw HoldingsError.Server() else Page(listOf(token("A")), null)
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()

            failing = true
            repo.refresh(address)
            advanceUntilIdle()

            assertEquals(2, source.tokensCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("A")), null), states.last().tokens)
            assertTrue(
                states.any { it.tokens == SectionState.Loaded(listOf(token("A")), null, refreshing = true) },
                "expected a refreshing state first, got $states",
            )

            job.cancel()
        }

    @Test
    fun retryIsANoOpUnlessTheSectionFailed() =
        runTest {
            val source =
                FakeSource(
                    tokensPage = { Page(listOf(token("A")), null) },
                    nftsPage = { chain, _ -> Page(listOf(nft(chain, "1")), null) },
                )
            val repo = repository(source)
            val job = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)
            assertEquals(Chains.all.size, source.nftCalls.size)

            repo.retry(address, Chains.Ethereum)
            repo.retryTokens(address)
            advanceUntilIdle()

            assertEquals(1, source.tokensCalls.size)
            assertEquals(Chains.all.size, source.nftCalls.size)

            job.cancel()
        }

    @Test
    fun refreshCancelsTheInFlightSourceCall() =
        runTest {
            var cancelled = false
            var first = true
            val source =
                FakeSource(
                    tokensPage = {
                        if (first) {
                            first = false
                            try {
                                awaitCancellation()
                            } catch (e: CancellationException) {
                                cancelled = true
                                throw e
                            }
                        } else {
                            Page(listOf(token("C")), null)
                        }
                    },
                )
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()
            val job = startCollecting(repo, states)
            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)

            repo.refresh(address)
            advanceUntilIdle()

            assertTrue(cancelled, "refresh left the in-flight source call running")
            assertEquals(2, source.tokensCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("C")), null), states.last().tokens)

            job.cancel()
        }

    @Test
    fun cancellingTheLastCollectorCancelsTheInFlightCalls() =
        runTest {
            var cancelled = false
            val source =
                FakeSource(
                    tokensPage = {
                        try {
                            awaitCancellation()
                        } catch (e: CancellationException) {
                            cancelled = true
                            throw e
                        }
                    },
                    nftsPage = { _, _ -> awaitCancellation() },
                )
            val repo = repository(source)
            val job = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)

            job.cancel()
            advanceUntilIdle()

            assertTrue(cancelled)
        }

    @Test
    fun cancellingOneOfTwoCollectorsKeepsTheSharedCall() =
        runTest {
            var cancelled = false
            val source =
                FakeSource(
                    tokensPage = {
                        try {
                            awaitCancellation()
                        } catch (e: CancellationException) {
                            cancelled = true
                            throw e
                        }
                    },
                    nftsPage = { _, _ -> awaitCancellation() },
                )
            val repo = repository(source)
            val first = startCollecting(repo, mutableListOf())
            val second = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)

            first.cancel()
            advanceUntilIdle()

            assertFalse(cancelled)
            assertEquals(1, source.tokensCalls.size)
            second.cancel()
        }

    @Test
    fun theSessionIsOnlyTouchedOnTheRepositoryDispatcher() =
        runTest {
            val source = FakeSource(tokensPage = { Page(listOf(token("A")), null) })
            val repo = repository(source)
            val states = mutableListOf<HoldingsState>()

            // an unconfined collector runs on the calling stack; acquire/start/release must not follow it there
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    repo.holdings(address).collect { states += it }
                }
            assertEquals(0, states.size, "the session ran on the collector's stack: $states")

            advanceUntilIdle()
            assertEquals(1, source.tokensCalls.size)
            assertEquals(SectionState.Loaded(listOf(token("A")), null), states.last().tokens)

            job.cancel()
        }

    @Test
    fun actionsWithoutACollectorAreNoOps() =
        runTest {
            val source = FakeSource(tokensPage = { Page(listOf(token("A")), null) })
            val repo = repository(source)
            val job = startCollecting(repo, mutableListOf())
            advanceUntilIdle()
            job.cancel()
            advanceUntilIdle()
            val calls = source.tokensCalls.size

            repo.refresh(address)
            repo.retryTokens(address)
            repo.loadMoreTokens(address)
            advanceUntilIdle()

            assertEquals(calls, source.tokensCalls.size)
        }
}
