package io.github.untalfranfernandez.pontus.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class HoldingsModelTest {

    @Test
    fun chainsAreTheFiveSupportedEvmChainsInOrder() {
        assertEquals(
            listOf("ethereum", "polygon", "base", "arbitrum", "optimism"),
            Chains.all.map { it.id },
        )
        assertEquals(listOf("ETH", "POL", "ETH", "ETH", "ETH"), Chains.all.map { it.nativeSymbol })
        assertEquals(List(Chains.all.size) { ChainFamily.Evm }, Chains.all.map { it.family })
    }

    @Test
    fun sampleWalletsAreTheThreePresets() {
        assertEquals(
            listOf("Small wallet", "NFT collector (vitalik.eth)", "Empty wallet"),
            SampleWallets.all.map { it.label },
        )
        assertEquals(
            listOf(
                "0x14c8959f87ae2daef4161dbb667e4000244d9ccc",
                "0xd8da6bf26964af9d7eed9e03e53415d37aa96045",
                "0x869f114c48cc2d7aa5c35d0566dcf90690cc3488",
            ),
            SampleWallets.all.map { it.address.value },
        )
    }

    @Test
    fun pageCarriesItemsAndAnOpaqueCursor() {
        val page = Page(items = listOf("a"), next = PageCursor("cursor-1"))

        assertEquals(listOf("a"), page.items)
        assertEquals("cursor-1", page.next?.value)
    }
}
