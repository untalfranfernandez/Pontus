package io.github.untalfranfernandez.pontus.vendor.opensea

import io.github.untalfranfernandez.pontus.core.domain.SampleWallets
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.core.module.Module
import pontus.vendor.opensea.generated.resources.Res

private const val FIXTURES = "files/fixtures"
private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
private val tokensPath = Regex("^/api/v2/account/(0x[0-9a-f]{40})/tokens$")
private val nftsPath = Regex("^/api/v2/chain/(ethereum|polygon|base|arbitrum|optimism)/account/(0x[0-9a-f]{40})/nfts$")
private val envelopeName = Regex("-\\d{3}\\.json$")

// Folder per wallet address (lowercase), as in fixtures/README.md.
private val folderByAddress =
    mapOf(
        SampleWallets.SmallWallet.address.value to "small",
        SampleWallets.NftCollector.address.value to "vitalik",
        SampleWallets.EmptyWallet.address.value to "empty",
        FixtureWallets.ChainFailure to "vitalik",
    )
private const val VITALIK_TOKEN_PAGES = 8

/** Serves the recorded OpenSea responses (see fixtures/README.md); anything else is a logged 404, never a live call. */
public fun fixtureEngine(log: (String) -> Unit = ::println): HttpClientEngine =
    MockEngine { request ->
        val file = fixtureFor(request)
        if (file == null) {
            val path = request.url.encodedPath
            log("fixture engine: no fixture for ${request.url.encodedPathAndQuery}")
            respond("""{"errors":["no fixture for $path"]}""", HttpStatusCode.NotFound, jsonHeaders)
        } else {
            respondEnvelope(file, Res.readBytes("$FIXTURES/$file").decodeToString())
        }
    }

/** [fixtureEngine] bound to the real OpenSea adapter. */
public fun openSeaFixtureModule(): Module = openSeaModule(apiKey = "", engine = fixtureEngine())

private suspend fun fixtureFor(request: HttpRequestData): String? {
    val path = request.url.encodedPath
    val tokens = tokensPath.matchEntire(path)
    val nfts = nftsPath.matchEntire(path)
    return when {
        tokens != null -> {
            tokenPages(tokens.groupValues[1])?.let { pageAfter(it, request.url.parameters["cursor"]) }
        }

        nfts != null -> {
            nftPages(nfts.groupValues[1], nfts.groupValues[2])?.let { pageAfter(it, request.url.parameters["next"]) }
        }

        else -> {
            null
        }
    }
}

private fun tokenPages(address: String): List<String>? {
    val folder = folderByAddress[address] ?: return null
    val files =
        if (folder == "vitalik") {
            listOf("tokens.json") + (2..VITALIK_TOKEN_PAGES).map { "tokens-page$it.json" }
        } else {
            listOf("tokens.json")
        }
    return files.map { "$folder/$it" }
}

private fun nftPages(
    chain: String,
    address: String,
): List<String>? {
    val folder = folderByAddress[address]
    return when {
        folder == null -> {
            null
        }

        address == FixtureWallets.ChainFailure && chain == "polygon" -> {
            listOf("edge/nfts-polygon-500.json")
        }

        folder == "vitalik" && chain == "ethereum" -> {
            listOf("vitalik/nfts-ethereum.json", "vitalik/nfts-ethereum-page2.json")
        }

        else -> {
            listOf("$folder/nfts-$chain.json")
        }
    }
}

/** The first page for a null [cursor]; otherwise the page after the one whose `next` is [cursor], null if none. */
private suspend fun pageAfter(
    pages: List<String>,
    cursor: String?,
): String? =
    if (cursor == null) {
        pages.first()
    } else {
        val index =
            pages.indexOfFirst { page ->
                val body = Res.readBytes("$FIXTURES/$page").decodeToString()
                Json
                    .parseToJsonElement(body)
                    .jsonObject["next"]
                    ?.jsonPrimitive
                    ?.contentOrNull == cursor
            }
        if (index < 0) null else pages.getOrNull(index + 1)
    }

/** Serves an `-<status>.json` file as its `{status, headers, body}` envelope, any other file as a 200. */
internal fun MockRequestHandleScope.respondEnvelope(
    file: String,
    text: String,
): HttpResponseData {
    if (!envelopeName.containsMatchIn(file)) return respond(text, HttpStatusCode.OK, jsonHeaders)
    val envelope = Json.parseToJsonElement(text).jsonObject
    val headers =
        Headers.build {
            appendAll(jsonHeaders)
            envelope.getValue("headers").jsonObject.forEach { (name, value) ->
                remove(name) // envelopes repeat content-type; keep one of each
                append(name, value.jsonPrimitive.content)
            }
        }
    return respond(
        envelope.getValue("body").toString(),
        HttpStatusCode.fromValue(envelope.getValue("status").jsonPrimitive.int),
        headers,
    )
}
