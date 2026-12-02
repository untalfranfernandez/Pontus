package io.github.untalfranfernandez.pontus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class VendorTest {
    @Test
    fun nullIsLive() = assertEquals(Vendor.Live, Vendor.parse(null))

    @Test
    fun fixtureIsFixture() = assertEquals(Vendor.Fixture, Vendor.parse("fixture"))

    @Test
    fun unknownValueFailsNamingIt() {
        val error = assertFailsWith<IllegalArgumentException> { Vendor.parse("fixtur") }
        assertTrue("fixtur" in error.message.orEmpty())
    }
}
