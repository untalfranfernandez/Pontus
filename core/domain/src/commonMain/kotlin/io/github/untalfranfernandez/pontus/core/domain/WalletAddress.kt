package io.github.untalfranfernandez.pontus.core.domain

import kotlin.jvm.JvmInline

/** The public identifier a user looks holdings up by. Today only EVM hex addresses exist. */
sealed interface WalletAddress {
    companion object {
        /** Trims [input] and classifies it, reporting the first failing check in enum order. */
        fun parse(input: String): WalletAddressParseResult {
            val trimmed = input.trim()
            val reason = invalidAddressReason(trimmed)
            return if (reason == null) {
                WalletAddressParseResult.Valid(EvmAddress.of(trimmed))
            } else {
                WalletAddressParseResult.Invalid(reason)
            }
        }
    }
}

/** An EVM address, always stored lowercase. No ENS names and no checksum validation. */
@JvmInline
value class EvmAddress private constructor(
    val value: String,
) : WalletAddress {
    companion object {
        /**
         * Builds an address from a trusted/vendor string, throwing [IllegalArgumentException] when the
         * shape is not `0x` plus 40 hex characters. For user input use [WalletAddress.parse] instead.
         */
        fun of(input: String): EvmAddress {
            val trimmed = input.trim()
            val reason = invalidAddressReason(trimmed)
            require(reason == null) { "invalid EVM address ($reason): $input" }
            return EvmAddress(trimmed.lowercase())
        }
    }
}

/** Null when [input] (already trimmed) is a well-formed EVM address, else the first failing check. */
private fun invalidAddressReason(input: String): InvalidAddressReason? =
    when {
        input.isEmpty() -> InvalidAddressReason.Empty
        !input.startsWith("0x") -> InvalidAddressReason.MissingPrefix
        input.length != ADDRESS_LENGTH -> InvalidAddressReason.WrongLength
        !input.drop(2).all { it.isHexDigit() } -> InvalidAddressReason.NonHex
        else -> null
    }

private const val ADDRESS_LENGTH = 42

sealed interface WalletAddressParseResult {
    data class Valid(
        val address: WalletAddress,
    ) : WalletAddressParseResult

    data class Invalid(
        val reason: InvalidAddressReason,
    ) : WalletAddressParseResult
}

enum class InvalidAddressReason { Empty, MissingPrefix, WrongLength, NonHex }

private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
