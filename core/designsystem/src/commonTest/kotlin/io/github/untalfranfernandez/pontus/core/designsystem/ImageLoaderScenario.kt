package io.github.untalfranfernandez.pontus.core.designsystem

import coil3.PlatformContext
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.io.encoding.Base64
import kotlin.test.assertIs

private const val PNG_1X1 =
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/q842iQAAAABJRU5ErkJggg=="
private const val SVG = """<svg xmlns="http://www.w3.org/2000/svg" width="8" height="8"><rect width="8" height="8" fill="red"/></svg>"""

/** Criterion 7: one PNG, one SVG and one 404 give success, success, error. Run by a per-platform test. */
suspend fun assertImageLoaderResults(context: PlatformContext) {
    val engine =
        MockEngine { request ->
            when (request.url.encodedPath) {
                "/a.png" -> respond(Base64.decode(PNG_1X1), headers = headersOf(HttpHeaders.ContentType, "image/png"))
                "/b.svg" -> respond(SVG, headers = headersOf(HttpHeaders.ContentType, "image/svg+xml"))
                else -> respondError(HttpStatusCode.NotFound)
            }
        }
    val loader = pontusImageLoader(context, HttpClient(engine))

    fun request(path: String) = ImageRequest.Builder(context).data("https://images.test$path").build()

    for (path in listOf("/a.png", "/b.svg")) {
        val result = loader.execute(request(path))
        assertIs<SuccessResult>(result, "$path: ${(result as? ErrorResult)?.throwable}")
    }
    assertIs<ErrorResult>(loader.execute(request("/missing.png")))
}
