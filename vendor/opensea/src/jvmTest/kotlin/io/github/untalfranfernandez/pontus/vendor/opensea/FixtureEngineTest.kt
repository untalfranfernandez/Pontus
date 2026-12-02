package io.github.untalfranfernandez.pontus.vendor.opensea

import io.github.untalfranfernandez.pontus.core.domain.Chains
import io.github.untalfranfernandez.pontus.core.domain.EvmAddress
import io.github.untalfranfernandez.pontus.core.domain.HoldingsError
import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.domain.PageCursor
import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import io.github.untalfranfernandez.pontus.core.network.createHttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val fixtureDir = File("src/commonMain/composeResources/files/fixtures")
private const val BASE = "https://api.opensea.io/api/v2"
private val small = SampleWallets.SmallWallet.address.value
private val vitalik = SampleWallets.NftCollector.address.value
private val empty = SampleWallets.EmptyWallet.address.value
private val chains = listOf("ethereum", "polygon", "base", "arbitrum", "optimism")
private const val TOKEN_QUERY = "limit=100&chains=ethereum&chains=polygon&chains=base&chains=arbitrum&chains=optimism"

private fun recorded(path: String) = File(fixtureDir, path).readText()

class FixtureEngineTest {
    private val logged = mutableListOf<String>()
    private val client = createHttpClient(fixtureEngine { logged += it })

    private suspend fun body(url: String): String = client.get(url).bodyAsText()

    @Test
    fun everyRecordedSampleWalletRequestReturnsTheRecordedBody() =
        runTest {
            assertEquals(recorded("small/tokens.json"), body("$BASE/account/$small/tokens?$TOKEN_QUERY"))
            assertEquals(recorded("empty/tokens.json"), body("$BASE/account/$empty/tokens?$TOKEN_QUERY"))
            assertEquals(recorded("vitalik/tokens.json"), body("$BASE/account/$vitalik/tokens?$TOKEN_QUERY"))
            for ((folder, wallet) in listOf("small" to small, "vitalik" to vitalik, "empty" to empty)) {
                for (chain in chains) {
                    assertEquals(
                        recorded("$folder/nfts-$chain.json"),
                        body("$BASE/chain/$chain/account/$wallet/nfts?limit=50"),
                    )
                }
            }
            assertTrue(logged.isEmpty(), logged.toString())
        }

    @Test
    fun vitalikTokenPagesOneToEightFollowTheCursorChain() =
        runTest {
            val source = OpenSeaHoldingsSource(fixtureEngine(), "")
            var cursor: PageCursor? = null
            var pages = 0
            do {
                val page = source.tokens(SampleWallets.NftCollector.address, Chains.all.toSet(), cursor)
                assertTrue(page.items.isNotEmpty())
                cursor = page.next
                pages++
            } while (cursor != null)
            assertEquals(8, pages)
        }

    @Test
    fun vitalikTokenPageBodiesMatchRecordedFiles() =
        runTest {
            var text = body("$BASE/account/$vitalik/tokens?$TOKEN_QUERY")
            for (page in 2..8) {
                val cursor = Regex("\"next\": \"([^\"]+)\"").find(text)!!.groupValues[1]
                text = body("$BASE/account/$vitalik/tokens?$TOKEN_QUERY&cursor=$cursor")
                assertEquals(recorded("vitalik/tokens-page$page.json"), text)
            }
        }

    @Test
    fun vitalikEthereumNftsSecondPageServedViaNext() =
        runTest {
            val source = OpenSeaHoldingsSource(fixtureEngine(), "")
            val first = source.nfts(SampleWallets.NftCollector.address, Chains.Ethereum, null)
            val second = source.nfts(SampleWallets.NftCollector.address, Chains.Ethereum, assertNotNull(first.next))
            assertTrue(second.items.isNotEmpty())
            val cursor = Regex("\"next\": \"([^\"]+)\"").find(recorded("vitalik/nfts-ethereum.json"))!!.groupValues[1]
            assertEquals(
                recorded("vitalik/nfts-ethereum-page2.json"),
                body("$BASE/chain/ethereum/account/$vitalik/nfts?limit=50&next=$cursor"),
            )
        }

    @Test
    fun unknownPathReturns404AndLogsOnce() =
        runTest {
            val response = client.get("$BASE/collections/foo")
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertTrue(response.bodyAsText().contains("/api/v2/collections/foo"))
            assertEquals(1, logged.size)
        }

    @Test
    fun unrecordedCursorReturns404AndLogsOnce() =
        runTest {
            val source = OpenSeaHoldingsSource(fixtureEngine { logged += it }, "")
            val last = SampleWallets.NftCollector.address
            val cursor = assertNotNull(source.nfts(last, Chains.Polygon, null).next)
            assertFailsWith<HoldingsError.Unexpected> { source.nfts(last, Chains.Polygon, cursor) }
            assertEquals(1, logged.size)
        }

    @Test
    fun unknownWalletReturns404() =
        runTest {
            val other = "0x1111111111111111111111111111111111111111"
            assertEquals(HttpStatusCode.NotFound, client.get("$BASE/account/$other/tokens?$TOKEN_QUERY").status)
            assertEquals(1, logged.size)
        }

    @Test
    fun unknownChainSlugOnKnownWalletReturns404() =
        runTest {
            assertEquals(HttpStatusCode.NotFound, client.get("$BASE/chain/zora/account/$vitalik/nfts?limit=50").status)
            assertEquals(1, logged.size)
        }

    @Test
    fun chainFailureWalletFailsPolygonNftsOnly() =
        runTest {
            val wallet = FixtureWallets.ChainFailure
            val source = OpenSeaHoldingsSource(fixtureEngine(), "")
            val address = EvmAddress.of(wallet)
            assertFailsWith<HoldingsError.Server> { source.nfts(address, Chains.Polygon, null) }
            assertEquals(recorded("vitalik/nfts-base.json"), body("$BASE/chain/base/account/$wallet/nfts?limit=50"))
            assertEquals(recorded("vitalik/tokens.json"), body("$BASE/account/$wallet/tokens?$TOKEN_QUERY"))
            assertNull(logged.firstOrNull())
        }

    @Test
    fun fixtureModuleResolvesHoldingsSource() {
        val koin = koinApplication { modules(openSeaFixtureModule()) }.koin
        assertIs<HoldingsSource>(koin.get<HoldingsSource>())
    }
}
