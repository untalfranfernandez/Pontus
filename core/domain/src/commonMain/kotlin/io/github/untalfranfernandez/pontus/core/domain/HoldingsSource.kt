package io.github.untalfranfernandez.pontus.core.domain

import kotlin.time.Duration

/**
 * The only way the domain reads holdings. Adapters map their vendor's shape onto these models;
 * nothing vendor-specific (slug, cursor format, error body) crosses this port.
 * Failures are thrown as [HoldingsError].
 */
interface HoldingsSource {
    suspend fun tokens(
        address: WalletAddress,
        chains: Set<Chain>,
        cursor: PageCursor?,
    ): Page<Token>

    suspend fun nfts(
        address: WalletAddress,
        chain: Chain,
        cursor: PageCursor?,
    ): Page<Nft>
}

sealed class HoldingsError(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class InvalidAddress : HoldingsError("The wallet address is not one the source can look up")

    class Unauthorized : HoldingsError("The source rejected the request credentials")

    class RateLimited(
        val retryAfter: Duration? = null,
    ) : HoldingsError("The source is rate limiting requests")

    class Network(
        cause: Throwable? = null,
    ) : HoldingsError("The source could not be reached", cause)

    class Server : HoldingsError("The source failed to serve the request")

    class Unexpected(
        cause: Throwable? = null,
    ) : HoldingsError("The source returned something unexpected", cause)
}
