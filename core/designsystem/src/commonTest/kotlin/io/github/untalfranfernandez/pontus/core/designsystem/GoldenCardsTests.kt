package io.github.untalfranfernandez.pontus.core.designsystem

import kotlin.test.Test

abstract class GoldenCardsTests {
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
    fun skeletonRow() = captureGoldens("skeleton_row")

    @Test
    fun skeletonCard() = captureGoldens("skeleton_card")

    @Test
    fun tokenRowFont2X() = captureDoubleFontScaleGolden("token_row_font2x")

    @Test
    fun nftCardFont2X() = captureDoubleFontScaleGolden("nft_card_font2x")
}
