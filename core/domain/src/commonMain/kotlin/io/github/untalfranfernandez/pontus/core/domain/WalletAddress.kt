package io.github.untalfranfernandez.pontus.core.domain

import kotlin.jvm.JvmInline

/** The public identifier a user looks holdings up by. Today only EVM hex addresses exist. */
sealed interface WalletAddress {

    companion object {
        /** Trims [input] and classifies it, reporting the first failing check in enum order. */
        fun parse(input: String): WalletAddressParseResult {
            val trimmed = input.trim()
            return when {
                trimmed.isEmpty() -> WalletAddressParseResult.Invalid(InvalidAddressReason.Empty)
                !trimmed.startsWith("0x") -> WalletAddressParseResult.Invalid(InvalidAddressReason.MissingPrefix)
                trimmed.length != EIP55_LENGTH -> WalletAddressParseResult.Invalid(InvalidAddressReason.WrongLength)
                !trimmed.drop(2).all { it.isHexDigit() } ->
                    WalletAddressParseResult.Invalid(InvalidAddressReason.NonHex)
                else -> WalletAddressParseResult.Valid(EvmAddress.of(trimmed))
            }
        }

        private const val EIP55_LENGTH = 42
    }
}

/** An EVM address, always stored lowercase. No ENS names and no checksum validation. */
@JvmInline
value class EvmAddress private constructor(val value: String) : WalletAddress {

    companion object {
        fun of(input: String): EvmAddress = EvmAddress(input.trim().lowercase())
    }
}

sealed interface WalletAddressParseResult {
    data class Valid(val address: WalletAddress) : WalletAddressParseResult
    data class Invalid(val reason: InvalidAddressReason) : WalletAddressParseResult
}

enum class InvalidAddressReason { Empty, MissingPrefix, WrongLength, NonHex }

private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
