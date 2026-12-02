package io.github.untalfranfernandez.pontus.feature.search

import androidx.compose.ui.unit.dp
import io.github.untalfranfernandez.pontus.core.domain.InvalidAddressReason

// shortcut: user-facing strings are Kotlin constants, move to Compose resources when the app is localised.
internal const val SEARCH_TITLE = "Look up a wallet"
internal const val SEARCH_PLACEHOLDER = "Wallet address (0x…)"
internal const val CLEAR_DESCRIPTION = "Clear address"
internal const val SUBMIT_LABEL = "View holdings"
internal const val SAMPLE_WALLETS_TITLE = "Sample wallets"
internal val MIN_ROW_HEIGHT = 48.dp

internal fun errorMessage(reason: InvalidAddressReason): String =
    when (reason) {
        InvalidAddressReason.Empty -> "Enter a wallet address"
        InvalidAddressReason.MissingPrefix -> "Address must start with 0x"
        InvalidAddressReason.WrongLength -> "Address must be 42 characters (0x + 40 hex)"
        InvalidAddressReason.NonHex -> "Address can only contain 0-9 and a-f"
    }
