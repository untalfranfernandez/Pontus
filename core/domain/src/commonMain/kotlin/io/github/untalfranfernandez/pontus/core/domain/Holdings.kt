package io.github.untalfranfernandez.pontus.core.domain

import kotlin.jvm.JvmInline

/** A fungible asset held on one chain, including that chain's native coin when [contract] is null. */
data class Token(
    val chain: Chain,
    val contract: EvmAddress?,
    val name: String,
    val symbol: String,
    val amount: TokenAmount,
    val fiatValue: FiatValue?,
    val imageUrl: String?,
)

/** A non-fungible item held on one chain, identified by its [contract] and [tokenId]. */
data class Nft(
    val chain: Chain,
    val contract: EvmAddress,
    val tokenId: String,
    val name: String?,
    val collection: String,
    val imageUrl: String?,
    val animationUrl: String?,
    val quantity: TokenAmount,
    val standard: TokenStandard,
    val description: String?,
)

enum class TokenStandard { Erc721, Erc1155, Other }

/** Fiat worth as the vendor reports it. No arithmetic happens on it. */
data class FiatValue(
    val amount: String,
    val currency: String,
)

/** An opaque vendor cursor. Only the adapter that produced it knows what it means. */
@JvmInline
value class PageCursor(
    val value: String,
)

/** One page of [items], plus the cursor for the next page when there is one. */
data class Page<T>(
    val items: List<T>,
    val next: PageCursor?,
)
