package io.github.untalfranfernandez.pontus.feature.search

import kotlin.test.Test

/** Every Search golden; each platform subclass adds only its runner annotations. */
abstract class SearchGoldenTests {
    @Test
    fun empty() = captureGoldens("search_empty")

    @Test
    fun invalid() = captureGoldens("search_invalid")

    @Test
    fun valid() = captureGoldens("search_valid")

    @Test
    fun validAtDoubleFontScale() = captureDoubleFontScaleGolden("search_valid_font2x")
}
