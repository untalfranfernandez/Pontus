package io.github.untalfranfernandez.pontus.core.designsystem

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// wider than the 320dp default so the 360.dp golden box is not clipped
@Config(qualifiers = "w400dp-h900dp")
class GoldenAndroidTest {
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
