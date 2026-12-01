package io.github.untalfranfernandez.pontus.vendor.opensea

import io.github.untalfranfernandez.pontus.core.domain.HoldingsSource
import io.github.untalfranfernandez.pontus.core.network.platformEngine
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds [HoldingsSource] to OpenSea. Pass a fake [engine] to serve fixtures instead of the network (ADR-0003). */
public fun openSeaModule(
    apiKey: String,
    engine: HttpClientEngine = platformEngine(),
): Module =
    module {
        single<HoldingsSource> { OpenSeaHoldingsSource(engine, apiKey) }
    }
