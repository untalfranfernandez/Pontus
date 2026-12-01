package io.github.untalfranfernandez.pontus.vendor.opensea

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
import io.github.untalfranfernandez.pontus.core.network.NetworkResult
import io.github.untalfranfernandez.pontus.core.network.createHttpClient
import io.github.untalfranfernandez.pontus.core.network.fetch
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.url
import io.ktor.http.HttpStatusCode
import kotlin.time.Duration.Companion.seconds

private const val BASE_URL = "https://api.opensea.io/api/v2"
private const val TOKENS_LIMIT = 100
private const val NFTS_LIMIT = 50
private const val NATIVE_COIN_ADDRESS = "0x0000000000000000000000000000000000000000"

// OpenSea's slug for each supported chain; slugs not listed here are unsupported and dropped
private val slugByChain: Map<Chain, String> =
    mapOf(
        Chains.Ethereum to "ethereum",
        Chains.Polygon to "polygon",
        Chains.Base to "base",
        Chains.Arbitrum to "arbitrum",
        Chains.Optimism to "optimism",
    )
private val chainBySlug: Map<String, Chain> = slugByChain.entries.associate { (chain, slug) -> slug to chain }

internal class OpenSeaHoldingsSource(
    engine: HttpClientEngine,
    private val apiKey: String,
) : HoldingsSource {
    private val client: HttpClient = createHttpClient(engine)

    override suspend fun tokens(
        address: WalletAddress,
        chains: Set<Chain>,
        cursor: PageCursor?,
    ): Page<Token> {
        val slugs = chains.mapNotNull { slugByChain[it] }
        // Omitting `chains` would ask for every chain, so a request with no mapped chain returns nothing.
        if (slugs.isEmpty()) return Page(emptyList(), null)
        val dto =
            get<TokenBalancesDto> {
                url("$BASE_URL/account/${address.hex()}/tokens")
                parameter("limit", TOKENS_LIMIT)
                slugs.forEach { parameter("chains", it) }
                cursor?.let { parameter("cursor", it.value) }
            }
        return mapping { Page(dto.tokenBalances.mapNotNull { it.toToken() }, dto.next?.let(::PageCursor)) }
    }

    override suspend fun nfts(
        address: WalletAddress,
        chain: Chain,
        cursor: PageCursor?,
    ): Page<Nft> {
        val slug = slugByChain[chain] ?: return Page(emptyList(), null)
        val dto =
            get<NftsDto> {
                url("$BASE_URL/chain/$slug/account/${address.hex()}/nfts")
                parameter("limit", NFTS_LIMIT)
                cursor?.let { parameter("next", it.value) }
            }
        return mapping { Page(dto.nfts.map { it.toNft(chain) }, dto.next?.let(::PageCursor)) }
    }

    private suspend inline fun <reified T> get(crossinline block: HttpRequestBuilder.() -> Unit): T =
        when (
            val result =
                client.fetch<T> {
                    header("x-api-key", apiKey)
                    block()
                }
        ) {
            is NetworkResult.Success -> {
                result.value
            }

            is NetworkResult.RateLimited -> {
                throw HoldingsError.RateLimited(result.retryAfterSeconds?.seconds)
            }

            is NetworkResult.Network -> {
                throw HoldingsError.Network(result.cause)
            }

            is NetworkResult.Malformed -> {
                throw HoldingsError.Unexpected(result.cause)
            }

            is NetworkResult.HttpError -> {
                throw when (HttpStatusCode.fromValue(result.status)) {
                    HttpStatusCode.BadRequest -> {
                        HoldingsError.InvalidAddress()
                    }

                    HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> {
                        HoldingsError.Unauthorized()
                    }

                    else -> {
                        if (result.status >= HttpStatusCode.InternalServerError.value) {
                            HoldingsError.Server()
                        } else {
                            HoldingsError.Unexpected()
                        }
                    }
                }
            }
        }
}

private fun WalletAddress.hex(): String =
    when (this) {
        is EvmAddress -> value
    }

/** Vendor values that break domain invariants (bad address, decimals) surface as [HoldingsError.Unexpected]. */
private inline fun <T> mapping(block: () -> T): T =
    try {
        block()
    } catch (e: IllegalArgumentException) {
        throw HoldingsError.Unexpected(e)
    }

private fun TokenBalanceDto.toToken(): Token? {
    val chain = chainBySlug[chain] ?: return null
    return Token(
        chain = chain,
        contract = EvmAddress.of(address).takeUnless { it.value == NATIVE_COIN_ADDRESS },
        name = name,
        symbol = symbol,
        amount = TokenAmount(quantityRaw, decimals),
        fiatValue = usdValue?.let { FiatValue(it, "USD") },
        imageUrl = imageUrl,
    )
}

private fun NftDto.toNft(chain: Chain) =
    Nft(
        chain = chain,
        contract = EvmAddress.of(contract),
        tokenId = identifier,
        name = name,
        collection = collection,
        imageUrl = displayImageUrl,
        animationUrl = displayAnimationUrl,
        quantity = TokenAmount(quantityString, 0),
        standard =
            when (tokenStandard.lowercase()) {
                "erc721" -> TokenStandard.Erc721
                "erc1155" -> TokenStandard.Erc1155
                else -> TokenStandard.Other
            },
        description = description,
    )
