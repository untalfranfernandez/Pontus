package io.github.untalfranfernandez.pontus.core.designsystem

import kotlin.test.Test

/** Every golden scene; each platform subclass adds only its runner annotations. */
abstract class GoldenTests {
    @Test
    fun type() = captureGoldens("type")

    @Test
    fun icons() = captureGoldens("icons")

    @Test
    fun chainBadge() = captureGoldens("chain_badge")

    @Test
    fun buttons() = captureGoldens("buttons")

    @Test
    fun identicon() = captureGoldens("identicon")

    @Test
    fun addressText() = captureGoldens("address_text")

    @Test
    fun sectionHeader() = captureGoldens("section_header")

    @Test
    fun emptyState() = captureGoldens("empty_state")

    @Test
    fun errorState() = captureGoldens("error_state")
}
