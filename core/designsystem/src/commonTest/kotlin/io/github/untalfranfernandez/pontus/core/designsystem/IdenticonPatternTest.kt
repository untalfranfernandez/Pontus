package io.github.untalfranfernandez.pontus.core.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class IdenticonPatternTest {
    private val vitalik = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045"

    @Test
    fun lowercaseAndChecksumCaseGiveEqualPatterns() {
        assertEquals(identiconPattern(vitalik), identiconPattern(vitalik.lowercase()))
    }

    @Test
    fun fiveDistinctAddressesGiveFiveDistinctPatterns() {
        val addresses =
            listOf(
                "0x14c8959F87ae2daef4161dBB667e4000244d9cCC",
                vitalik,
                "0x869f114c48cc2d7aa5c35d0566dcf90690cc3488",
                "0x" + "0".repeat(ADDRESS_HEX_LENGTH),
                "0x" + "f".repeat(ADDRESS_HEX_LENGTH),
            )
        assertEquals(addresses.size, addresses.map(::identiconPattern).toSet().size)
    }

    @Test
    fun patternIsMirroredAndMatchesPinnedValue() {
        val pattern = identiconPattern(vitalik)
        // pinned from an independent FNV-1a 32-bit computation
        val rows = pattern.cells.chunked(GRID).map { row -> row.joinToString("") { if (it) "#" else "." } }
        assertEquals(listOf("..#..", ".#.#.", "#...#", "#####", "..#.."), rows)
        assertEquals(PINNED_HUE, pattern.hue)
        pattern.cells.chunked(GRID).forEach { assertEquals(it, it.reversed()) }
        assertNotEquals(identiconPattern("0x" + "0".repeat(ADDRESS_HEX_LENGTH)), pattern)
    }

    @Test
    fun shortAddressKeepsHeadAndTail() {
        assertEquals("0xd8dA…6045", shortAddress(vitalik))
    }

    @Test
    fun shortAddressLeavesShortInputUnchanged() {
        assertEquals("0x12345678", shortAddress("0x12345678"))
        assertEquals("0x1234…678a", shortAddress("0x12345678a"))
        assertEquals("", shortAddress(""))
    }

    private companion object {
        const val ADDRESS_HEX_LENGTH = 40
        const val GRID = 5
        const val PINNED_HUE = 219
    }
}
