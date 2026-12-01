package io.github.untalfranfernandez.pontus.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The engine each platform ships with: OkHttp on Android and JVM, Darwin on iOS. */
expect fun platformEngine(): HttpClientEngine

/**
 * The one client the app talks HTTP through: JSON in and out, central timeouts, bounded retries,
 * headers logged only in debug builds. Pass an [engine] to talk to a fake server (ADR-0003).
 */
fun createHttpClient(
    engine: HttpClientEngine = platformEngine(),
    debug: Boolean = false,
    logger: Logger = Logger.SIMPLE,
): HttpClient = HttpClient(engine) {
    expectSuccess = false

    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }

    install(HttpRequestRetry) {
        retryOnExceptionIf { _, _ -> false } // retrying a failed send would mask timeouts
        retryIf(maxRetries = 2) { _, response ->
            // Ktor takes the longer of our backoff and Retry-After, so anything asking for more than 10 s is not retried
            val retryAfter = response.headers[HttpHeaders.RetryAfter]?.toLongOrNull()
            when {
                retryAfter != null && retryAfter > 10L -> false
                response.status.value in 500..599 -> true
                else -> response.status.value == 429 && retryAfter != null
            }
        }
        // 1 s, 2 s, … ; Ktor takes the longer of this and a Retry-After that asked for a retry above
        delayMillis { retry -> 1_000L * (1L shl (retry - 1)) }
    }

    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 20_000
    }

    if (debug) {
        install(Logging) {
            this.logger = logger
            sanitizeHeader { name -> name.equals("x-api-key", ignoreCase = true) }
        }
    }
}

/** Runs one request and maps its outcome; never throws for transport or decoding failures. */
suspend inline fun <reified T> HttpClient.fetch(crossinline block: HttpRequestBuilder.() -> Unit): NetworkResult<T> {
    return try {
        val response = request { block() }
        when {
            response.status.isSuccess() -> NetworkResult.Success(response.body<T>())
            response.status == HttpStatusCode.TooManyRequests ->
                NetworkResult.RateLimited(response.headers[HttpHeaders.RetryAfter]?.toLongOrNull())
            else -> NetworkResult.HttpError(response.status.value)
        }
    } catch (e: CancellationException) {
        // Ktor cancels the call with the timeout as cause; only that counts as a network failure
        var cause: Throwable = e
        while (cause is CancellationException && cause.cause != null) cause = cause.cause!!
        if (cause is IOException) {
            currentCoroutineContext().ensureActive() // the caller gave up: stay cancelled, report no outcome
            NetworkResult.Network(cause)
        } else {
            throw e
        }
    } catch (e: IOException) {
        NetworkResult.Network(e)
    } catch (e: ContentConvertException) {
        NetworkResult.Malformed(e)
    } catch (e: SerializationException) {
        NetworkResult.Malformed(e)
    } catch (e: NoTransformationFoundException) {
        NetworkResult.Malformed(e)
    }
}
