package io.github.untalfranfernandez.pontus.core.data

import io.github.untalfranfernandez.pontus.core.domain.Chain
import io.github.untalfranfernandez.pontus.core.domain.Chains
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.domain.Nft
import io.github.untalfranfernandez.pontus.core.domain.Page
import io.github.untalfranfernandez.pontus.core.domain.PageCursor
import io.github.untalfranfernandez.pontus.core.domain.Token
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

private val TOKENS_TTL = 60.seconds
private val NFTS_TTL = 300.seconds

/** Loads holdings for one address, caches them and shares one session between its collectors. */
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

    /** Everything loaded so far for [address]; each collector starts whatever its section is missing. */
    fun holdings(address: WalletAddress): Flow<HoldingsState> = flow {
        val session = acquire(address)
        try {
            session.start()
            emitAll(session.state)
        } finally {
            release(address, session)
        }
    }.flowOn(confined)

    /** Bypasses the cache for every section of [address] and refetches page 1. */
    fun refresh(address: WalletAddress) {
        actions.launch {
            val session = sessions[address] ?: return@launch
            session.loadTokens(force = true)
            chains.forEach { session.loadNfts(it, force = true) }
        }
    }

    /** Refetches the NFTs of [chain], only when that section failed. */
    fun retry(address: WalletAddress, chain: Chain) {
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

    fun loadMore(address: WalletAddress, chain: Chain) {
        actions.launch { sessions[address]?.loadMoreNfts(chain) }
    }

    fun loadMoreTokens(address: WalletAddress) {
        actions.launch { sessions[address]?.loadMoreTokens() }
    }

    private fun acquire(address: WalletAddress): Session =
        sessions.getOrPut(address) { Session(address) }.also { it.collectors++ }

    private fun release(address: WalletAddress, session: Session) {
        if (--session.collectors == 0) {
            sessions.remove(address)
            session.close()
        }
    }

    private fun Throwable.asHoldingsError(): HoldingsError =
        this as? HoldingsError ?: HoldingsError.Unexpected(this)

    private inner class Session(private val address: WalletAddress) {

        private val _state = MutableStateFlow(
            HoldingsState(
                tokens = SectionState.Loading,
                nfts = chains.associateWith<Chain, SectionState<Nft>> { SectionState.Loading },
            ),
        )

        val state: StateFlow<HoldingsState> = _state

        var collectors = 0

        private val job = SupervisorJob()
        private val scope = CoroutineScope(job + confined)
        private val inFlight = mutableMapOf<Pair<HoldingsKey, PageCursor?>, Deferred<Page<*>>>()
        private val sectionJobs = mutableMapOf<HoldingsKey, Job>()
        private val loadMoreJobs = mutableMapOf<HoldingsKey, Job>()

        fun close() = job.cancel()

        fun start() {
            loadTokens(force = false)
            chains.forEach { loadNfts(it, force = false) }
        }

        fun loadTokens(force: Boolean) {
            val key = HoldingsKey(address, chains.toSet(), AssetKind.Tokens)
            startSection(key, force) {
                val cached = cache.get<Token>(key)
                if (cached != null && !force && clock.now() - cached.fetchedAt < TOKENS_TTL) {
                    _state.update { it.copy(tokens = SectionState.Loaded(cached.items, cached.next)) }
                    return@startSection
                }
                _state.update {
                    it.copy(
                        tokens = if (cached == null) {
                            SectionState.Loading
                        } else {
                            SectionState.Loaded(cached.items, cached.next, refreshing = true)
                        },
                    )
                }
                try {
                    // revalidation replaces the whole entry: a kept tail would sit behind a cursor that no longer matches it
                    val page = fetch(key, null) { source.tokens(address, key.chains, null) }
                    cache.put(key, CachedPages(page.items, page.next, clock.now()))
                    _state.update { it.copy(tokens = SectionState.Loaded(page.items, page.next)) }
                } catch (e: CancellationException) {
                    throw e
                } catch (cause: Throwable) {
                    _state.update {
                        it.copy(
                            tokens = if (cached == null) {
                                SectionState.Failed(cause.asHoldingsError())
                            } else {
                                SectionState.Loaded(cached.items, cached.next)
                            },
                        )
                    }
                }
            }
        }

        fun loadNfts(chain: Chain, force: Boolean) {
            val key = HoldingsKey(address, setOf(chain), AssetKind.Nfts)
            startSection(key, force) {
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
                try {
                    val page = fetch(key, null) { source.nfts(address, chain, null) }
                    cache.put(key, CachedPages(page.items, page.next, clock.now()))
                    setNfts(chain, SectionState.Loaded(page.items, page.next))
                } catch (e: CancellationException) {
                    throw e
                } catch (cause: Throwable) {
                    setNfts(
                        chain,
                        if (cached == null) {
                            SectionState.Failed(cause.asHoldingsError())
                        } else {
                            SectionState.Loaded(cached.items, cached.next)
                        },
                    )
                }
            }
        }

        fun loadMoreTokens() {
            val key = HoldingsKey(address, chains.toSet(), AssetKind.Tokens)
            val loaded = _state.value.tokens
            if (loaded !is SectionState.Loaded) return
            val cursor = loaded.next ?: return
            if (loaded.loadingMore) return
            _state.update { it.copy(tokens = loaded.copy(loadingMore = true, loadMoreError = null)) }
            loadMoreJobs.remove(key)?.cancel()
            loadMoreJobs[key] = scope.launch {
                try {
                    val page = fetch(key, cursor) { source.tokens(address, key.chains, cursor) }
                    _state.update { current ->
                        val tokens = current.tokens
                        if (tokens is SectionState.Loaded) {
                            current.copy(
                                tokens = tokens.copy(
                                    items = tokens.items + page.items,
                                    next = page.next,
                                    loadingMore = false,
                                ),
                            )
                        } else {
                            current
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
            if (loaded !is SectionState.Loaded) return
            val cursor = loaded.next ?: return
            if (loaded.loadingMore) return
            setNfts(chain, loaded.copy(loadingMore = true, loadMoreError = null))
            loadMoreJobs.remove(key)?.cancel()
            loadMoreJobs[key] = scope.launch {
                try {
                    val page = fetch(key, cursor) { source.nfts(address, chain, cursor) }
                    _state.update { current ->
                        val nfts = current.nfts[chain]
                        if (nfts is SectionState.Loaded) {
                            current.copy(
                                nfts = current.nfts + (chain to nfts.copy(
                                    items = nfts.items + page.items,
                                    next = page.next,
                                    loadingMore = false,
                                )),
                            )
                        } else {
                            current
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (cause: Throwable) {
                    _state.update { current ->
                        val nfts = current.nfts[chain]
                        if (nfts is SectionState.Loaded) {
                            current.copy(
                                nfts = current.nfts + (chain to nfts.copy(
                                    loadingMore = false,
                                    loadMoreError = cause.asHoldingsError(),
                                )),
                            )
                        } else {
                            current
                        }
                    }
                }
            }
        }

        private fun setNfts(chain: Chain, value: SectionState<Nft>) {
            _state.update { it.copy(nfts = it.nfts + (chain to value)) }
        }

        /** Launch a page-1 load; [force] drops the cached entry and any in-flight work for that section. */
        private fun startSection(key: HoldingsKey, force: Boolean, block: suspend () -> Unit) {
            if (force) {
                sectionJobs.remove(key)?.cancel()
                loadMoreJobs.remove(key)?.cancel()
            }
            sectionJobs[key] = scope.launch { block() }
        }

        /** Concurrent identical requests share one source call. */
        private suspend fun <T> fetch(
            key: HoldingsKey,
            cursor: PageCursor?,
            call: suspend () -> Page<T>,
        ): Page<T> {
            val flight = key to cursor
            inFlight[flight]?.let { @Suppress("UNCHECKED_CAST") return it.await() as Page<T> }
            val deferred = scope.async { call() }
            inFlight[flight] = deferred
            try {
                return deferred.await()
            } finally {
                inFlight.remove(flight)
            }
        }
    }
}
