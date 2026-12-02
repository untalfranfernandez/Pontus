package io.github.untalfranfernandez.pontus.core.designsystem

import coil3.ColorImage
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.svg.SvgDecoder
import io.ktor.client.HttpClient

private const val PLACEHOLDER_COLOR = 0x338A939BL
private const val ERROR_COLOR = 0x33EB5757L

/**
 * The app must install the result as the Coil singleton (e.g. `setSingletonImageLoaderFactory`),
 * or [PontusImage] uses Coil's default.
 * [httpClient] must carry no auth header: NFT image hosts are third parties (D1).
 */
fun pontusImageLoader(
    context: PlatformContext,
    httpClient: HttpClient,
): ImageLoader =
    ImageLoader
        .Builder(context)
        .components {
            add(KtorNetworkFetcherFactory(httpClient))
            add(SvgDecoder.Factory())
        }.placeholder(ColorImage(PLACEHOLDER_COLOR.toInt()))
        .error(ColorImage(ERROR_COLOR.toInt()))
        .build()
