package io.github.untalfranfernandez.pontus.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class WalletAddressTest {
    private val sampleWallets =
        listOf(
            "0x14c8959F87ae2daef4161dBB667e4000244d9cCC",
            "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045",
            "0x869f114c48cc2d7aa5c35d0566dcf90690cc3488",
        )

    @Test
    fun sampleWalletsParseToLowercaseAddresses() {
        for (input in sampleWallets) {
            val result = WalletAddress.parse(input)

            assertIs<WalletAddressParseResult.Valid>(result)
            assertEquals(input.lowercase(), (result.address as EvmAddress).value)
        }
    }

    @Test
    fun surroundingWhitespaceIsIgnored() {
        for (input in sampleWallets) {
            val result = WalletAddress.parse("  $input\n")

            assertIs<WalletAddressParseResult.Valid>(result)
            assertEquals(EvmAddress.of(input), result.address)
        }
    }

    @Test
    fun ofRejectsInvalidShape() {
        for (input in listOf("", "vitalik.eth", "0x123", "0x" + "g".repeat(40))) {
            assertFailsWith<IllegalArgumentException>(input) { EvmAddress.of(input) }
        }
    }

    @Test
    fun invalidInputsReportTheFirstFailingReason() {
        val cases =
            listOf(
                "" to InvalidAddressReason.Empty,
                "   " to InvalidAddressReason.Empty,
                "vitalik.eth" to InvalidAddressReason.MissingPrefix,
                "0x123" to InvalidAddressReason.WrongLength,
                "0x" + "a".repeat(41) to InvalidAddressReason.WrongLength,
                "0x" + "g".repeat(40) to InvalidAddressReason.NonHex,
            )

        for ((input, reason) in cases) {
            val result = WalletAddress.parse(input)

            assertIs<WalletAddressParseResult.Invalid>(result, input)
            assertEquals(reason, result.reason, input)
        }
    }
}
