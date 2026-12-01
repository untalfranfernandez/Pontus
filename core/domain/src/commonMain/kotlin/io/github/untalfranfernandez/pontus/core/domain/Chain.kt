package io.github.untalfranfernandez.pontus.core.domain

/** A blockchain on which a wallet address can hold assets. */
data class Chain(
    val id: String,
    val family: ChainFamily,
    val displayName: String,
    val nativeSymbol: String,
)

/** Chains that share one address format and one wallet address space. */
sealed interface ChainFamily {
    data object Evm : ChainFamily
}

object Chains {
    val Ethereum = Chain("ethereum", ChainFamily.Evm, "Ethereum", "ETH")
    val Polygon = Chain("polygon", ChainFamily.Evm, "Polygon", "POL")
    val Base = Chain("base", ChainFamily.Evm, "Base", "ETH")
    val Arbitrum = Chain("arbitrum", ChainFamily.Evm, "Arbitrum", "ETH")
    val Optimism = Chain("optimism", ChainFamily.Evm, "Optimism", "ETH")

    val all: List<Chain> = listOf(Ethereum, Polygon, Base, Arbitrum, Optimism)
}
