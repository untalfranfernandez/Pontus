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
    fun searchFieldEmpty() = captureGoldens("search_field_empty")

    @Test
    fun searchFieldFilled() = captureGoldens("search_field_filled")

    @Test
    fun underlineTabs() = captureGoldens("underline_tabs")

    @Test
    fun tokenRow() = captureGoldens("token_row")

    @Test
    fun tokenRowNoFiat() = captureGoldens("token_row_no_fiat")

    @Test
    fun nftCard() = captureGoldens("nft_card")

    @Test
    fun identicon() = captureGoldens("identicon")

    @Test
    fun addressText() = captureGoldens("address_text")

    @Test
    fun skeletonRow() = captureGoldens("skeleton_row")

    @Test
    fun skeletonCard() = captureGoldens("skeleton_card")

    @Test
    fun emptyState() = captureGoldens("empty_state")

    @Test
    fun errorState() = captureGoldens("error_state")

    @Test
    fun sectionHeader() = captureGoldens("section_header")

    @Test
    fun buttons() = captureGoldens("buttons")

    @Test
    fun tokenRowFont2x() = captureGolden("token_row_font2x", darkTheme = false, fontScale = 2f) { GoldenScene("token_row_font2x") }

    @Test
    fun nftCardFont2x() = captureGolden("nft_card_font2x", darkTheme = false, fontScale = 2f) { GoldenScene("nft_card_font2x") }
}
