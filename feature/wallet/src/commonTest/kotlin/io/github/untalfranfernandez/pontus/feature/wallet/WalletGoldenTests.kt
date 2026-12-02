package io.github.untalfranfernandez.pontus.feature.wallet

import kotlin.test.Test

/** Every golden scene; each platform subclass adds only its runner annotations. */
abstract class WalletGoldenTests {
    @Test
    fun loading() = captureGoldens("wallet_loading")

    @Test
    fun loaded() = captureGoldens("wallet_loaded")

    @Test
    fun empty() = captureGoldens("wallet_empty")

    @Test
    fun error() = captureGoldens("wallet_error")
}
