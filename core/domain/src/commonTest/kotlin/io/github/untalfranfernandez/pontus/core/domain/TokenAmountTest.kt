package io.github.untalfranfernandez.pontus.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TokenAmountTest {
    @Test
    fun exactAndCompactFormats() {
        val cases =
            listOf(
                // raw, decimals, exact, compact
                listOf("934048806455946449", "18", "0.934048806455946449", "0.9340"),
                listOf("30002309255968834506", "9", "30002309255.968834506", "30.0B"),
                listOf("0", "18", "0", "0"),
                listOf("1", "18", "0.000000000000000001", "<0.0001"),
                listOf("123456789012345678901234", "18", "123456.789012345678901234", "123.4K"),
                listOf("9223372036854775808", "0", "9223372036854775808", "9223372.0T"),
                listOf("123", "0", "123", "123.0000"),
                listOf("999999999", "0", "999999999", "999.9M"),
                listOf("000123", "0", "123", "123.0000"),
                listOf("1", "4", "0.0001", "0.0001"),
                listOf("1", "5", "0.00001", "<0.0001"),
                listOf("1000", "0", "1000", "1.0K"),
                listOf("99999999", "5", "999.99999", "999.9999"),
                listOf("999999", "0", "999999", "999.9K"),
                listOf("1000000", "0", "1000000", "1.0M"),
            )

        for (case in cases) {
            val (raw, decimals, exact) = case
            val compact = case[3]
            val amount = TokenAmount(raw, decimals.toInt())

            assertEquals(exact, amount.toExactString(), "$raw/$decimals exact")
            assertEquals(compact, amount.toCompactString(), "$raw/$decimals compact")
        }
    }

    @Test
    fun rejectsMalformedAmounts() {
        for (raw in listOf("", "-1", "1.5")) {
            assertFailsWith<IllegalArgumentException>(raw) { TokenAmount(raw, 0) }
        }
        assertFailsWith<IllegalArgumentException> { TokenAmount("1", -1) }
        // ERC-20 decimals is a uint8, so 256 is out of range (and would overflow decimals + 1)
        assertFailsWith<IllegalArgumentException> { TokenAmount("1", 256) }
    }
}
