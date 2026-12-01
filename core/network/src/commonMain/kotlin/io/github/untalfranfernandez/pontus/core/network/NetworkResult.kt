package io.github.untalfranfernandez.pontus.core.network

/**
 * Outcome of one request, small enough for the adapters (e.g. `vendor:opensea`) to translate into domain errors.
 */
sealed interface NetworkResult<out T> {
    data class Success<T>(
        val value: T,
    ) : NetworkResult<T>

    sealed interface Failure : NetworkResult<Nothing>

    /** Any non-2xx answer other than 429; the body is dropped, adapters map by status. */
    data class HttpError(
        val status: Int,
    ) : Failure

    /** 429. [retryAfterSeconds] is the server's `Retry-After`, or null when it sent none. */
    data class RateLimited(
        val retryAfterSeconds: Long?,
    ) : Failure

    /** The request never produced a response: timeout, DNS, TLS, connection reset. */
    data class Network(
        val cause: Throwable,
    ) : Failure

    /** A response arrived but did not decode into the requested type. */
    data class Malformed(
        val cause: Throwable,
    ) : Failure
}
