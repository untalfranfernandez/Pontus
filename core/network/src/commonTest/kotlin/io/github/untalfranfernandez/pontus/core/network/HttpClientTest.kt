package io.github.untalfranfernandez.pontus.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.request.header
import io.ktor.client.request.url
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val ENDPOINT = "https://api.example.com/v1/thing"
private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
private const val PAYLOAD = """{"name":"pontus"}"""

@Serializable
private data class Payload(
    val name: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HttpClientTest {
    @Test
    fun retriesOnServerErrorThenSucceeds() =
        runTest {
            var attempts = 0
            val engine =
                MockEngine {
                    attempts++
                    if (attempts < 3) {
                        respond("", HttpStatusCode.InternalServerError)
                    } else {
                        respond(PAYLOAD, HttpStatusCode.OK, jsonHeaders)
                    }
                }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertEquals(NetworkResult.Success(Payload("pontus")), result)
            assertEquals(3, engine.requestHistory.size)
        }

    @Test
    fun givesUpAfterTwoRetriesOnServerError() =
        runTest {
            val engine = MockEngine { respond("", HttpStatusCode.InternalServerError) }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertEquals(NetworkResult.HttpError(500), result)
            assertEquals(3, engine.requestHistory.size)
        }

    @Test
    fun retriesOnceOnShortRetryAfterInVirtualTime() =
        runTest {
            var attempts = 0
            val engine =
                MockEngine {
                    attempts++
                    if (attempts == 1) {
                        respond("", HttpStatusCode.TooManyRequests, headersOf(HttpHeaders.RetryAfter, "3"))
                    } else {
                        respond(PAYLOAD, HttpStatusCode.OK, jsonHeaders)
                    }
                }
            val startedAt = currentTime

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertEquals(NetworkResult.Success(Payload("pontus")), result)
            assertEquals(2, attempts)
            // 3 s, above the 1 s backoff: only the header can explain the wait
            assertTrue(currentTime - startedAt >= 3_000, "waited ${currentTime - startedAt} ms instead of Retry-After")
        }

    @Test
    fun doesNotRetryServerErrorWithLongRetryAfter() =
        runTest {
            val engine =
                MockEngine {
                    respond("", HttpStatusCode.ServiceUnavailable, headersOf(HttpHeaders.RetryAfter, "3600"))
                }
            val startedAt = currentTime

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertEquals(NetworkResult.HttpError(503), result)
            assertEquals(1, engine.requestHistory.size)
            assertTrue(currentTime - startedAt < 60_000, "slept ${currentTime - startedAt} ms on a 3600 s Retry-After")
        }

    @Test
    fun doesNotRetryOnLongRetryAfter() =
        runTest {
            val engine =
                MockEngine {
                    respond("", HttpStatusCode.TooManyRequests, headersOf(HttpHeaders.RetryAfter, "60"))
                }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertEquals(NetworkResult.RateLimited(60), result)
            assertEquals(1, engine.requestHistory.size)
        }

    @Test
    fun doesNotRetryWithoutRetryAfter() =
        runTest {
            val engine = MockEngine { respond("", HttpStatusCode.TooManyRequests) }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertEquals(NetworkResult.RateLimited(null), result)
            assertEquals(1, engine.requestHistory.size)
        }

    @Test
    fun requestTimeoutMapsToNetwork() =
        runTest {
            // the engine runs on the test scheduler so the 20 s request timeout elapses in virtual time
            val engine =
                MockEngine.create {
                    dispatcher = StandardTestDispatcher(testScheduler)
                    addHandler {
                        delay(60_000)
                        respondOk()
                    }
                }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertIs<NetworkResult.Network>(result)
            assertIs<HttpRequestTimeoutException>(result.cause, "timed out on something else: ${result.cause}")
        }

    @Test
    fun unknownJsonKeyIsIgnored() =
        runTest {
            val engine = MockEngine { respond("""{"name":"pontus","extra":42}""", HttpStatusCode.OK, jsonHeaders) }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertEquals(NetworkResult.Success(Payload("pontus")), result)
        }

    @Test
    fun invalidJsonIsMalformed() =
        runTest {
            val engine = MockEngine { respond("""{"name":""", HttpStatusCode.OK, jsonHeaders) }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertIs<NetworkResult.Malformed>(result)
        }

    @Test
    fun nonJsonBodyIsMalformed() =
        runTest {
            val engine =
                MockEngine {
                    respond("<html>", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "text/html"))
                }

            val result = createHttpClient(engine).fetch<Payload> { url(ENDPOINT) }

            assertIs<NetworkResult.Malformed>(result)
        }

    @Test
    fun debugLoggingRedactsApiKey() =
        runTest {
            val lines = mutableListOf<String>()
            val logger =
                object : Logger {
                    override fun log(message: String) {
                        lines += message
                    }
                }
            val engine = MockEngine { respond(PAYLOAD, HttpStatusCode.OK, jsonHeaders) }

            createHttpClient(engine, debug = true, logger = logger)
                .fetch<Payload> {
                    url(ENDPOINT)
                    header("x-api-key", "test-key")
                }

            val log = lines.joinToString("\n")
            assertFalse(log.contains("test-key"), "api key leaked into the log:\n$log")
            assertTrue(log.contains("x-api-key"), "the api key header was not logged at all:\n$log")
            assertTrue(log.contains("REQUEST: $ENDPOINT"), "no request line in the log:\n$log")
        }

    @Test
    fun silentWithoutDebug() =
        runTest {
            val lines = mutableListOf<String>()
            val logger =
                object : Logger {
                    override fun log(message: String) {
                        lines += message
                    }
                }
            val engine = MockEngine { respond(PAYLOAD, HttpStatusCode.OK, jsonHeaders) }

            createHttpClient(engine, debug = false, logger = logger).fetch<Payload> { url(ENDPOINT) }

            assertTrue(lines.isEmpty(), "expected no log without debug, got:\n${lines.joinToString("\n")}")
        }

    @Test
    fun rethrowsCancellation() =
        runTest {
            val engine = MockEngine { throw CancellationException("cancelled by the caller") }

            val result = runCatching { createHttpClient(engine).fetch<Payload> { url(ENDPOINT) } }

            assertIs<CancellationException>(result.exceptionOrNull())
        }
}
