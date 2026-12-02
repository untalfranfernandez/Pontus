package io.github.untalfranfernandez.pontus.core.data

import io.github.untalfranfernandez.pontus.core.domain.Chain
import io.github.untalfranfernandez.pontus.core.domain.Chains
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.domain.Nft
import io.github.untalfranfernandez.pontus.core.domain.Token
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

private val TOKENS_TTL = 60.seconds
private val NFTS_TTL = 300.seconds

/**
 * Loads holdings for one address and caches them. A collector shares one session with the others, and a session runs
 * at most one load per section, so identical requests from it are single-flight by construction.
 */
class HoldingsRepository(
    private val source: HoldingsSource,
    private val cache: HoldingsCache,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher,
    private val chains: List<Chain> = Chains.all,
) {
    // sessions and their maps are only touched on [confined], so no locking is needed
    private val confined = dispatcher.limitedParallelism(1)
    private val actions = CoroutineScope(SupervisorJob() + confined)
    private val sessions = mutableMapOf<WalletAddress, Session>()

    /** Everything loaded so far for [address]; the session loads it once and later collectors join it. */
    fun holdings(address: WalletAddress): Flow<HoldingsState> =
        flow {
            val session = acquire(address)
            try {
                emitAll(session.state)
            } finally {
                release(address, session)
            }
        }.flowOn(confined)

    /** Bypasses the cache for every section of [address] and refetches page 1; the job ends when they settle. */
    fun refresh(address: WalletAddress): Job =
        actions.launch {
            val session = sessions[address] ?: return@launch
            session.loadTokens(force = true)
            chains.forEach { session.loadNfts(it, force = true) }
            session.joinSections()
        }

    /** Refetches the NFTs of [chain], only when that section failed. */
    fun retry(
        address: WalletAddress,
        chain: Chain,
    ) {
        actions.launch {
            val session = sessions[address] ?: return@launch
            if (session.state.value.nfts[chain] !is SectionState.Failed) return@launch
            session.loadNfts(chain, force = true)
        }
    }

    /** Refetches the tokens of [address], only when that section failed. */
    fun retryTokens(address: WalletAddress) {
        actions.launch {
            val session = sessions[address] ?: return@launch
            if (session.state.value.tokens !is SectionState.Failed) return@launch
            session.loadTokens(force = true)
        }
    }

    fun loadMore(
        address: WalletAddress,
        chain: Chain,
    ) {
        actions.launch { sessions[address]?.loadMoreNfts(chain) }
    }

    fun loadMoreTokens(address: WalletAddress) {
        actions.launch { sessions[address]?.loadMoreTokens() }
    }

    private fun acquire(address: WalletAddress): Session {
        val existing = sessions[address]
        if (existing != null) {
            existing.collectors++
            return existing
        }
        val session = Session(address)
        session.collectors = 1
        sessions[address] = session
        session.start()
        return session
    }

    private fun release(
        address: WalletAddress,
        session: Session,
    ) {
        if (--session.collectors == 0) {
            sessions.remove(address)
            session.close()
        }
    }

    private fun Throwable.asHoldingsError(): HoldingsError = this as? HoldingsError ?: HoldingsError.Unexpected(this)

    private inner class Session(
        private val address: WalletAddress,
    ) {
        private val _state =
            MutableStateFlow(
                HoldingsState(
                    tokens = SectionState.Loading,
                    nfts = chains.associateWith<Chain, SectionState<Nft>> { SectionState.Loading },
                ),
            )

        val state: StateFlow<HoldingsState> = _state

        var collectors = 0

        private val job = SupervisorJob()
        private val scope = CoroutineScope(job + confined)
        private val sectionJobs = mutableMapOf<HoldingsKey, Job>()
        private val loadMoreJobs = mutableMapOf<HoldingsKey, Job>()

        fun close() = job.cancel()

        suspend fun joinSections() = sectionJobs.values.toList().joinAll()

        fun start() {
            loadTokens(force = false)
            chains.forEach { loadNfts(it, force = false) }
        }

        fun loadTokens(force: Boolean) {
            val key = HoldingsKey(address, chains.toSet(), AssetKind.Tokens)
            startSection(key) {
                val cached = cache.get<Token>(key)
                if (cached != null && !force && clock.now() - cached.fetchedAt < TOKENS_TTL) {
                    _state.update { it.copy(tokens = SectionState.Loaded(cached.items, cached.next)) }
                    return@startSection
                }
                _state.update {
                    it.copy(
                        tokens =
                            if (cached == null) {
                                SectionState.Loading
                            } else {
                                SectionState.Loaded(cached.items, cached.next, refreshing = true)
                            },
                    )
                }
                @Suppress("TooGenericExceptionCaught") // trust boundary: an adapter may throw anything
                try {
                    // revalidation replaces the whole entry: a kept tail would sit behind a cursor
                    // that no longer matches it
                    val page = source.tokens(address, key.chains, null)
                    loadMoreJobs.remove(key)?.cancel()
                    cache.put(key, CachedPages(page.items, page.next, clock.now()))
                    _state.update { it.copy(tokens = SectionState.Loaded(page.items, page.next)) }
                } catch (e: CancellationException) {
                    throw e
                } catch (cause: Throwable) {
                    // a failed refresh keeps what the section shows now, it does not roll back to the cached page 1
                    _state.update { current ->
                        val tokens = current.tokens
                        current.copy(
                            tokens =
                                if (tokens is SectionState.Loaded) {
                                    tokens.copy(refreshing = false)
                                } else {
                                    SectionState.Failed(cause.asHoldingsError())
                                },
                        )
                    }
                }
            }
        }

        fun loadNfts(
            chain: Chain,
            force: Boolean,
        ) {
            val key = HoldingsKey(address, setOf(chain), AssetKind.Nfts)
            startSection(key) {
                val cached = cache.get<Nft>(key)
                if (cached != null && !force && clock.now() - cached.fetchedAt < NFTS_TTL) {
                    setNfts(chain, SectionState.Loaded(cached.items, cached.next))
                    return@startSection
                }
                setNfts(
                    chain,
                    if (cached == null) {
                        SectionState.Loading
                    } else {
                        SectionState.Loaded(cached.items, cached.next, refreshing = true)
                    },
                )
                @Suppress("TooGenericExceptionCaught") // trust boundary: an adapter may throw anything
                try {
                    val page = source.nfts(address, chain, null)
                    loadMoreJobs.remove(key)?.cancel()
                    cache.put(key, CachedPages(page.items, page.next, clock.now()))
                    setNfts(chain, SectionState.Loaded(page.items, page.next))
                } catch (e: CancellationException) {
                    throw e
                } catch (cause: Throwable) {
                    // a failed refresh keeps what the section shows now, it does not roll back to the cached page 1
                    _state.update { current ->
                        val nfts = current.nfts[chain]
                        current.copy(
                            nfts =
                                current.nfts + (
                                    chain to
                                        if (nfts is SectionState.Loaded) {
                                            nfts.copy(refreshing = false)
                                        } else {
                                            SectionState.Failed(cause.asHoldingsError())
                                        }
                                ),
                        )
                    }
                }
            }
        }

        fun loadMoreTokens() {
            val key = HoldingsKey(address, chains.toSet(), AssetKind.Tokens)
            val loaded = _state.value.tokens
            if (loaded !is SectionState.Loaded || loaded.loadingMore) return
            val cursor = loaded.next ?: return
            _state.update { it.copy(tokens = loaded.copy(loadingMore = true, loadMoreError = null)) }
            loadMoreJobs.remove(key)?.cancel()
            loadMoreJobs[key] =
                scope.launch {
                    @Suppress("TooGenericExceptionCaught") // trust boundary: an adapter may throw anything
                    try {
                        val page = source.tokens(address, key.chains, cursor)
                        val current = _state.value.tokens
                        // a page 1 load since this one started replaced the cursor: the page belongs to no list anymore
                        if (current is SectionState.Loaded && current.next == cursor) {
                            val items = current.items + page.items
                            // write through, keeping the page-1 fetch time so load-more does not extend the TTL
                            val fetchedAt = cache.get<Token>(key)?.fetchedAt ?: clock.now()
                            cache.put(key, CachedPages(items, page.next, fetchedAt))
                            _state.update {
                                it.copy(tokens = current.copy(items = items, next = page.next, loadingMore = false))
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (cause: Throwable) {
                        _state.update { current ->
                            val tokens = current.tokens
                            if (tokens is SectionState.Loaded) {
                                current.copy(
                                    tokens = tokens.copy(loadingMore = false, loadMoreError = cause.asHoldingsError()),
                                )
                            } else {
                                current
                            }
                        }
                    }
                }
        }

        fun loadMoreNfts(chain: Chain) {
            val key = HoldingsKey(address, setOf(chain), AssetKind.Nfts)
            val loaded = _state.value.nfts[chain]
            if (loaded !is SectionState.Loaded || loaded.loadingMore) return
            val cursor = loaded.next ?: return
            setNfts(chain, loaded.copy(loadingMore = true, loadMoreError = null))
            loadMoreJobs.remove(key)?.cancel()
            loadMoreJobs[key] =
                scope.launch {
                    @Suppress("TooGenericExceptionCaught") // trust boundary: an adapter may throw anything
                    try {
                        val page = source.nfts(address, chain, cursor)
                        val current = _state.value.nfts[chain]
                        // a page 1 load since this one started replaced the cursor: the page belongs to no list anymore
                        if (current is SectionState.Loaded && current.next == cursor) {
                            val items = current.items + page.items
                            // write through, keeping the page-1 fetch time so load-more does not extend the TTL
                            cache.put(key, CachedPages(items, page.next, cache.get<Nft>(key)?.fetchedAt ?: clock.now()))
                            setNfts(chain, current.copy(items = items, next = page.next, loadingMore = false))
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (cause: Throwable) {
                        _state.update { current ->
                            val nfts = current.nfts[chain]
                            if (nfts is SectionState.Loaded) {
                                current.copy(
                                    nfts =
                                        current.nfts + (
                                            chain to
                                                nfts.copy(
                                                    loadingMore = false,
                                                    loadMoreError = cause.asHoldingsError(),
                                                )
                                        ),
                                )
                            } else {
                                current
                            }
                        }
                    }
                }
        }

        private fun setNfts(
            chain: Chain,
            value: SectionState<Nft>,
        ) {
            _state.update { it.copy(nfts = it.nfts + (chain to value)) }
        }

        /** Launch a page-1 load, cancelling whatever was still running for that section. */
        private fun startSection(
            key: HoldingsKey,
            block: suspend () -> Unit,
        ) {
            sectionJobs.remove(key)?.cancel()
            loadMoreJobs.remove(key)?.cancel()
            sectionJobs[key] = scope.launch { block() }
        }
    }
}
