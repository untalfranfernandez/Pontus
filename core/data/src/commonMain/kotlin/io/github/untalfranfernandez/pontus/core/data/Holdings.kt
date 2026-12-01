package io.github.untalfranfernandez.pontus.core.data

import io.github.untalfranfernandez.pontus.core.domain.Chain
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.Nft
import io.github.untalfranfernandez.pontus.core.domain.PageCursor
import io.github.untalfranfernandez.pontus.core.domain.Token
import io.github.untalfranfernandez.pontus.core.domain.WalletAddress
import kotlin.time.Instant

enum class AssetKind { Tokens, Nfts }

/** What one cache entry and one section is about: an address, a chain set and an asset kind. */
data class HoldingsKey(val address: WalletAddress, val chains: Set<Chain>, val kind: AssetKind)

/** Everything loaded so far for one key. */
data class CachedPages<T>(val items: List<T>, val next: PageCursor?, val fetchedAt: Instant)

/** Cache seam (ADR-0002). In-memory today, disk later. */
interface HoldingsCache {
    fun <T> get(key: HoldingsKey): CachedPages<T>?
    fun <T> put(key: HoldingsKey, value: CachedPages<T>)
    fun remove(key: HoldingsKey)
}

class InMemoryHoldingsCache : HoldingsCache {

    private val entries = mutableMapOf<HoldingsKey, CachedPages<*>>()

    @Suppress("UNCHECKED_CAST")
    override fun <T> get(key: HoldingsKey): CachedPages<T>? = entries[key] as CachedPages<T>?

    override fun <T> put(key: HoldingsKey, value: CachedPages<T>) {
        entries[key] = value
    }

    override fun remove(key: HoldingsKey) {
        entries.remove(key)
    }
}

/** Load state of one section: the token list, or the NFTs of one chain. */
sealed interface SectionState<out T> {

    data object Loading : SectionState<Nothing>

    data class Loaded<T>(
        val items: List<T>,
        val next: PageCursor?,
        val refreshing: Boolean = false,
        val loadingMore: Boolean = false,
        val loadMoreError: HoldingsError? = null,
    ) : SectionState<T>

    data class Failed(val error: HoldingsError) : SectionState<Nothing>
}

data class HoldingsState(
    val tokens: SectionState<Token>,
    val nfts: Map<Chain, SectionState<Nft>>,
)
