package io.github.untalfranfernandez.pontus.core.domain

/** A labelled wallet address offered as a choice in search. */
data class SampleWallet(
    val label: String,
    val address: EvmAddress,
)

object SampleWallets {
    val SmallWallet = SampleWallet("Small wallet", EvmAddress.of("0x14c8959F87ae2daef4161dBB667e4000244d9cCC"))
    val NftCollector =
        SampleWallet("NFT collector (vitalik.eth)", EvmAddress.of("0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045"))
    val EmptyWallet = SampleWallet("Empty wallet", EvmAddress.of("0x869f114c48cc2d7aa5c35d0566dcf90690cc3488"))

    val all: List<SampleWallet> = listOf(SmallWallet, NftCollector, EmptyWallet)
}
