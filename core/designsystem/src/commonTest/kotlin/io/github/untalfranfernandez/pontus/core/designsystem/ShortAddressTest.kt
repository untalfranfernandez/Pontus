package io.github.untalfranfernandez.pontus.core.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals

class ShortAddressTest {
    @Test
    fun keepsHeadAndTail() {
        assertEquals("0xd8dA…6045", shortAddress(SAMPLE_ADDRESS))
    }

    @Test
    fun leavesShortInputUnchanged() {
        assertEquals("0x12345678", shortAddress("0x12345678"))
        assertEquals("0x1234…678a", shortAddress("0x12345678a"))
        assertEquals("", shortAddress(""))
    }
}
