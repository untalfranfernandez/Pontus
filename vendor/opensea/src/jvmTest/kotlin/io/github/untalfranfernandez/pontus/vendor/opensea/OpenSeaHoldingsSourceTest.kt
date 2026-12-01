package io.github.untalfranfernandez.pontus.vendor.opensea

import io.github.untalfranfernandez.pontus.core.domain.Chain
import io.github.untalfranfernandez.pontus.core.domain.ChainFamily
import io.github.untalfranfernandez.pontus.core.domain.Chains
import io.github.untalfranfernandez.pontus.core.domain.FiatValue
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.domain.PageCursor
import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import io.github.untalfranfernandez.pontus.core.domain.TokenStandard
import io.github.untalfranfernandez.pontus.core.domain.toExactString
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.dsl.koinApplication
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

private val fixtureDir = File("src/commonMain/composeResources/files/fixtures")
private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

private fun fixture(path: String): String = File(fixtureDir, path).readText()

/** Serves [body] with [status] to every request and records the requests. */
private fun engineOf(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
    extraHeaders: Map<String, String> = emptyMap(),
): MockEngine {
    val headers =
        Headers.build {
            appendAll(jsonHeaders)
            extraHeaders.forEach { (name, value) ->
                remove(name) // envelope fixtures repeat content-type; keep one of each
                append(name, value)
            }
        }
    return MockEngine { respond(body, status, headers) }
}

/** Serves an `{status, headers, body}` envelope fixture. */
private fun envelopeEngine(path: String): MockEngine {
    val envelope = Json.parseToJsonElement(fixture(path)).jsonObject
    return engineOf(
        envelope.getValue("body").toString(),
        HttpStatusCode.fromValue(envelope.getValue("status").jsonPrimitive.int),
        envelope.getValue("headers").jsonObject.mapValues { it.value.jsonPrimitive.content },
    )
}

private fun sourceOn(engine: MockEngine): HoldingsSource = OpenSeaHoldingsSource(engine, "test-key")

private suspend fun singleNft(
    path: String,
    chain: Chain,
) = sourceOn(engineOf(fixture(path))).nfts(small, chain, null).items.single()

private const val NATIVE = "\"0x0000000000000000000000000000000000000000\""

private val small = SampleWallets.SmallWallet.address
private val vitalik = SampleWallets.NftCollector.address
private val empty = SampleWallets.EmptyWallet.address
private val allChains = Chains.all.toSet()

/** OpenSea slugs for [Chains.all], in the same order. */
private val expectedChainSlugs = listOf("ethereum", "polygon", "base", "arbitrum", "optimism")

/** A chain [Chains] knows nothing about: the adapter owns the slug mapping and drops it. */
private val unsupportedChain = Chain("bnb", ChainFamily.Evm, "BNB Chain", "BNB")

class OpenSeaHoldingsSourceTest {
    @Test
    fun smallWalletHasOneEthTokenWithExactAmount() =
        runTest {
            val page = sourceOn(engineOf(fixture("small/tokens.json"))).tokens(small, allChains, null)

            val token = page.items.single()
            assertEquals(Chains.Ethereum, token.chain)
            assertNull(token.contract) // 0x000…000 is the chain's native coin
            assertEquals("ETH", token.symbol)
            assertEquals("0.934048806455946449", token.amount.toExactString())
            assertEquals(FiatValue("1543.49697169", "USD"), token.fiatValue)
            assertEquals("https://raw2.seadn.io/currency_logos/ETH.svg", token.imageUrl)
            assertNull(page.next)
        }

    @Test
    fun smallWalletHasThreePolygonNfts() =
        runTest {
            val page = sourceOn(engineOf(fixture("small/nfts-polygon.json"))).nfts(small, Chains.Polygon, null)

            assertEquals(3, page.items.size)
            val first = page.items.first()
            assertEquals(Chains.Polygon, first.chain)
            assertEquals("0xa9a6a3626993d487d2dbda3173cf58ca1a9d9e9f", first.contract.value)
            assertEquals(TokenStandard.Erc721, first.standard)
            assertEquals("1", first.quantity.toExactString())
            assertEquals(0, first.quantity.decimals)
            assertEquals("unstoppable-domains-polygon", first.collection)
            assertNotNull(first.imageUrl)
            assertNull(first.animationUrl)
        }

    @Test
    fun emptyWalletHasEmptyPagesWithoutCursor() =
        runTest {
            val source = sourceOn(engineOf(fixture("empty/tokens.json")))
            val tokens = source.tokens(empty, allChains, null)
            assertTrue(tokens.items.isEmpty())
            assertNull(tokens.next)

            val nfts = sourceOn(engineOf(fixture("empty/nfts-base.json"))).nfts(empty, Chains.Base, null)
            assertTrue(nfts.items.isEmpty())
            assertNull(nfts.next)
        }

    @Test
    fun vitalikTokensPageOneHasCursorThatPageTwoSendsBack() =
        runTest {
            val engine =
                MockEngine { request ->
                    val cursor = request.url.parameters["cursor"]
                    respond(
                        fixture(
                            if (cursor ==
                                null
                            ) {
                                "vitalik/tokens.json"
                            } else {
                                "vitalik/tokens-page2.json"
                            },
                        ),
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }
            val source = sourceOn(engine)

            val page1 = source.tokens(vitalik, allChains, null)
            assertEquals(100, page1.items.size)
            val cursor = assertNotNull(page1.next)

            val page2 = source.tokens(vitalik, allChains, cursor)
            assertTrue(page2.items.isNotEmpty())
            assertEquals(
                cursor.value,
                engine.requestHistory
                    .last()
                    .url.parameters["cursor"],
            )
            assertNull(
                engine.requestHistory
                    .first()
                    .url.parameters["cursor"],
            )
        }

    @Test
    fun nftsSendNextCursorBackAndExposeNewOne() =
        runTest {
            val engine = engineOf(fixture("vitalik/nfts-ethereum.json"))
            val page = sourceOn(engine).nfts(vitalik, Chains.Ethereum, null)
            val next = assertNotNull(page.next)

            sourceOn(engine).nfts(vitalik, Chains.Ethereum, next)
            assertEquals(
                next.value,
                engine.requestHistory
                    .last()
                    .url.parameters["next"],
            )
        }

    // ---- requests ----

    @Test
    fun nftRequestUsesPathPerChainLimitAndApiKey() =
        runTest {
            val engine = engineOf(fixture("empty/nfts-base.json"))
            val source = sourceOn(engine)
            Chains.all.forEach { source.nfts(small, it, null) }

            assertEquals(expectedChainSlugs.size, engine.requestHistory.size)
            engine.requestHistory.zip(expectedChainSlugs).forEach { (request, slug) ->
                assertEquals(
                    "/api/v2/chain/$slug/account/${small.value}/nfts",
                    request.url.encodedPath,
                )
                assertEquals("50", request.url.parameters["limit"])
                assertNull(request.url.parameters["next"])
                assertEquals("test-key", request.headers["x-api-key"])
                assertEquals("api.opensea.io", request.url.host)
            }
        }

    @Test
    fun tokenRequestRepeatsChainsAndSendsLimitAndApiKey() =
        runTest {
            val engine = engineOf(fixture("empty/tokens.json"))
            sourceOn(engine).tokens(small, setOf(Chains.Ethereum, Chains.Base), null)

            val request: HttpRequestData = engine.requestHistory.single()
            assertTrue(request.url.encodedPath.endsWith("/tokens"))
            assertTrue(request.url.encodedPath.startsWith("/api/v2/account/0x"))
            assertEquals(listOf("ethereum", "base"), request.url.parameters.getAll("chains"))
            assertEquals("100", request.url.parameters["limit"])
            assertNull(request.url.parameters["cursor"])
            assertEquals("test-key", request.headers["x-api-key"])
        }

    @Test
    fun tokensWithEmptyChainSetReturnEmptyPageWithoutRequest() =
        runTest {
            val engine = engineOf(fixture("empty/tokens.json"))
            val page = sourceOn(engine).tokens(small, emptySet(), null)

            assertTrue(page.items.isEmpty())
            assertNull(page.next)
            assertTrue(engine.requestHistory.isEmpty())
        }

    @Test
    fun tokensWithNoSupportedChainReturnEmptyPageWithoutRequest() =
        runTest {
            val engine = engineOf(fixture("empty/tokens.json"))
            val page = sourceOn(engine).tokens(small, setOf(unsupportedChain), null)

            assertTrue(page.items.isEmpty())
            assertNull(page.next)
            assertTrue(engine.requestHistory.isEmpty())
        }

    @Test
    fun tokensRequestMappingDropsUnsupportedChains() =
        runTest {
            val engine = engineOf(fixture("empty/tokens.json"))
            sourceOn(engine).tokens(small, setOf(Chains.Ethereum, unsupportedChain), null)

            assertEquals(
                listOf("ethereum"),
                engine.requestHistory
                    .single()
                    .url.parameters
                    .getAll("chains"),
            )
        }

    @Test
    fun nftsOnUnsupportedChainReturnEmptyPageWithoutRequest() =
        runTest {
            val engine = engineOf(fixture("empty/nfts-base.json"))
            val page = sourceOn(engine).nfts(small, unsupportedChain, null)

            assertTrue(page.items.isEmpty())
            assertNull(page.next)
            assertTrue(engine.requestHistory.isEmpty())
        }

    // ---- edge fixtures ----

    @Test
    fun invalidAddress400MapsToInvalidAddress() =
        runTest {
            val source = sourceOn(envelopeEngine("edge/tokens-invalid-address-400.json"))
            assertFailsWith<HoldingsError.InvalidAddress> { source.tokens(small, allChains, null) }
        }

    @Test
    fun rateLimit429MapsToRateLimitedWithRetryAfter() =
        runTest {
            val source = sourceOn(envelopeEngine("edge/tokens-429.json"))
            val error = assertFailsWith<HoldingsError.RateLimited> { source.tokens(small, allChains, null) }
            assertEquals(30.seconds, error.retryAfter)
        }

    @Test
    fun server500MapsToServer() =
        runTest {
            val source = sourceOn(envelopeEngine("edge/nfts-polygon-500.json"))
            assertFailsWith<HoldingsError.Server> { source.nfts(vitalik, Chains.Polygon, null) }
        }

    @Test
    fun malformedBodyMapsToUnexpected() =
        runTest {
            val source = sourceOn(engineOf(fixture("edge/tokens-malformed.json")))
            assertFailsWith<HoldingsError.Unexpected> { source.tokens(small, allChains, null) }
        }

    @Test
    fun unknownChainSlugIsDropped() =
        runTest {
            val page = sourceOn(engineOf(fixture("edge/tokens-unknown-chain.json"))).tokens(small, allChains, null)
            assertTrue(page.items.isEmpty())
        }

    @Test
    fun hugeQuantityStaysExact() =
        runTest {
            val page = sourceOn(engineOf(fixture("edge/tokens-huge-quantity.json"))).tokens(small, allChains, null)
            assertEquals(
                "340282366920938463463374607431768211455.5",
                page.items
                    .single()
                    .amount
                    .toExactString(),
            )
            assertEquals(
                FiatValue("561966120498922244255859262935342248172414.58500000", "USD"),
                page.items.single().fiatValue,
            )
        }

    @Test
    fun tokensWithNextExposeCursor() =
        runTest {
            val page = sourceOn(engineOf(fixture("edge/tokens-with-next.json"))).tokens(small, allChains, null)
            assertEquals(1, page.items.size)
            assertNotNull(page.next)
        }

    @Test
    fun nftWithoutImageHasNoUrls() =
        runTest {
            val nft = singleNft("edge/nfts-no-image.json", Chains.Ethereum)
            assertNull(nft.imageUrl)
            assertNull(nft.animationUrl)
        }

    @Test
    fun animationOnlyNftKeepsAnimationUrl() =
        runTest {
            val nft = singleNft("edge/nfts-animation-only.json", Chains.Ethereum)
            assertNull(nft.imageUrl)
            assertEquals(
                "https://raw2.seadn.io/ethereum/0x4f8730e0b32b04beaa5757e5aea3aef970e5b/anim.mp4",
                nft.animationUrl,
            )
        }

    @Test
    fun erc1155QuantityAndStandardAreMapped() =
        runTest {
            val nft = singleNft("edge/nfts-erc1155-quantity.json", Chains.Arbitrum)
            assertEquals(TokenStandard.Erc1155, nft.standard)
            assertEquals("500001", nft.quantity.toExactString())
        }

    @Test
    fun nsfwNftIsStillMapped() =
        runTest {
            val nft = singleNft("edge/nfts-nsfw.json", Chains.Arbitrum)
            assertNotNull(nft.imageUrl)
        }

    @Test
    fun svgImageUrlIsKept() =
        runTest {
            val nft = singleNft("edge/nfts-svg-image.json", Chains.Arbitrum)
            assertTrue(assertNotNull(nft.imageUrl).endsWith(".svg"))
        }

    // ---- synthetic errors and mapping failures ----

    @Test
    fun status401And403MapToUnauthorized() =
        runTest {
            listOf(HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden).forEach { status ->
                val source = sourceOn(engineOf("""{"errors":["no"]}""", status))
                assertFailsWith<HoldingsError.Unauthorized> { source.tokens(small, allChains, null) }
                assertFailsWith<HoldingsError.Unauthorized> { source.nfts(small, Chains.Base, null) }
            }
        }

    @Test
    fun otherClientErrorMapsToUnexpected() =
        runTest {
            val source = sourceOn(engineOf("{}", HttpStatusCode.NotFound))
            assertFailsWith<HoldingsError.Unexpected> { source.tokens(small, allChains, null) }
        }

    @Test
    fun failingEngineMapsToNetwork() =
        runTest {
            val source = sourceOn(MockEngine { throw IOException("down") })
            assertFailsWith<HoldingsError.Network> { source.tokens(small, allChains, null) }
        }

    @Test
    fun badVendorAddressMapsToUnexpected() =
        runTest {
            val body = fixture("small/tokens.json").replace(NATIVE, "\"0xnope\"")
            val source = sourceOn(engineOf(body))
            assertFailsWith<HoldingsError.Unexpected> { source.tokens(small, allChains, null) }
        }

    @Test
    fun badDecimalsMapToUnexpected() =
        runTest {
            val body = fixture("small/tokens.json").replace("\"decimals\": 18", "\"decimals\": 999")
            val source = sourceOn(engineOf(body))
            assertFailsWith<HoldingsError.Unexpected> { source.tokens(small, allChains, null) }
        }

    @Test
    fun unknownTokenStandardMapsToOther() =
        runTest {
            val body = fixture("edge/nfts-no-image.json").replace("\"erc721\"", "\"cryptopunks\"")
            val nft = sourceOn(engineOf(body)).nfts(small, Chains.Ethereum, null).items.single()
            assertEquals(TokenStandard.Other, nft.standard)
        }

    // ---- Koin ----

    @Test
    fun koinModuleResolvesHoldingsSource() {
        val koin = koinApplication { modules(openSeaModule("k", engineOf(fixture("empty/tokens.json")))) }.koin
        assertIs<HoldingsSource>(koin.get<HoldingsSource>())
    }
}
