package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import pontus.core.designsystem.generated.resources.Res
import pontus.core.designsystem.generated.resources.ic_clear
import pontus.core.designsystem.generated.resources.ic_copy
import pontus.core.designsystem.generated.resources.ic_empty
import pontus.core.designsystem.generated.resources.ic_error
import pontus.core.designsystem.generated.resources.ic_search

const val SAMPLE_ADDRESS = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045"
const val LONG_NAME = "Extraordinarily long display name for 40"
const val LONG_AMOUNT = "123456.789012 ETH"
const val LONG_FIAT = "$1,234,567.89"
private val CardWidth = 168.dp
private val Pad = 16.dp

private val scenes: Map<String, @Composable () -> Unit> =
    mapOf(
        "type" to { TypeScene() },
        "icons" to { IconsScene() },
        "chain_badge" to { ChainBadgeScene() },
        "buttons" to { ButtonsScene() },
        "identicon" to { IdenticonScene() },
        "search_field_empty" to { SearchField("", {}, "Search OpenSea", "Clear", Modifier.padding(Pad)) },
        "search_field_filled" to { SearchField("vitalik.eth", {}, "Search OpenSea", "Clear", Modifier.padding(Pad)) },
        "underline_tabs" to { UnderlineTabs(listOf("Tokens", "NFTs", "Activity"), 0, {}) },
        "address_text" to { AddressText(SAMPLE_ADDRESS, "Copy address", {}, Modifier.padding(Pad)) },
        "token_row" to { TokenRow("Ether", "0.0047 ETH", "\$14.55", null, "ethereum") },
        "token_row_no_fiat" to { TokenRow("Mystery token", "1200 MYS", null, null, "unknown-chain") },
        "token_row_font2x" to { TokenRow(LONG_NAME, LONG_AMOUNT, LONG_FIAT, null, "polygon") },
        "skeleton_row" to { SkeletonRow() },
        "nft_card" to { CardBox { NftCard("Renga #6771", "Renga", null, "base") } },
        "nft_card_font2x" to { CardBox { NftCard(LONG_NAME, "Renga", null, "optimism") } },
        "skeleton_card" to { CardBox { SkeletonCard() } },
        "empty_state" to { EmptyState("No results found", "Try another address.", Modifier, "Clear search", {}) },
        "error_state" to { ErrorState("Something went wrong", "We could not load this wallet.", "Retry", {}) },
        "section_header" to { SectionHeader("Tokens") },
    )

/** Scene shown by the golden named [name]; the same scenes run on Android and iOS. */
@Composable
fun GoldenScene(
    name: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier) { scenes.getValue(name)() }
}

@Composable
private fun CardBox(content: @Composable () -> Unit) {
    Box(Modifier.padding(Pad).width(CardWidth)) { content() }
}

/** Every text style of the theme, so the `type` golden proves Inter and JetBrains Mono load. */
@Composable
private fun TypeScene() {
    val type = MaterialTheme.typography
    Column(Modifier.padding(Pad), verticalArrangement = Arrangement.spacedBy(PontusSpacing.s)) {
        Text("0.0047 ETH", style = type.displaySmall)
        Text("No results found", style = type.titleLarge)
        Text("Details", style = type.titleMedium)
        Text("Vitalik Buterin", style = type.titleSmall)
        Text("Holdings of a wallet address", style = type.bodyMedium)
        Text("Search", style = type.labelLarge)
        Text("Floor: 0.08 PRIME", style = type.bodySmall)
        Text("ERC721 · ETHEREUM", style = type.labelSmall)
        Text(SAMPLE_ADDRESS, style = type.bodySmall.copy(fontFamily = pontusMonoFontFamily()))
    }
}

@Composable
private fun IconsScene() {
    Row(Modifier.padding(Pad), horizontalArrangement = Arrangement.spacedBy(PontusSpacing.l)) {
        listOf(
            Res.drawable.ic_search,
            Res.drawable.ic_clear,
            Res.drawable.ic_copy,
            Res.drawable.ic_error,
            Res.drawable.ic_empty,
        ).forEach { Icon(painterResource(it), null, Modifier.size(32.dp), MaterialTheme.colorScheme.onSurface) }
    }
}

@Composable
private fun ChainBadgeScene() {
    Row(Modifier.padding(Pad), horizontalArrangement = Arrangement.spacedBy(PontusSpacing.m)) {
        listOf("ethereum", "polygon", "base", "arbitrum", "optimism", "unknown-chain")
            .forEach { ChainBadge(it, it, Modifier.size(40.dp)) }
    }
}

@Composable
private fun IdenticonScene() {
    Row(Modifier.padding(Pad), horizontalArrangement = Arrangement.spacedBy(PontusSpacing.m)) {
        listOf(
            "0x14c8959F87ae2daef4161dBB667e4000244d9cCC",
            SAMPLE_ADDRESS,
            "0x869f114c48cc2d7aa5c35d0566dcf90690cc3488",
            "0x0000000000000000000000000000000000000000",
            "0xffffffffffffffffffffffffffffffffffffffff",
        ).forEach { Identicon(it, size = 56.dp) }
    }
}

@Composable
private fun ButtonsScene() {
    Column(Modifier.padding(Pad), verticalArrangement = Arrangement.spacedBy(PontusSpacing.m)) {
        PrimaryButton("Search", {})
        SecondaryButton("Clear filters", {})
        PontusTextButton("Learn more", {})
        Row(horizontalArrangement = Arrangement.spacedBy(PontusSpacing.m)) {
            PontusIconButton(Res.drawable.ic_clear, "Clear", {})
            PontusIconButton(Res.drawable.ic_copy, "Copy", {})
        }
    }
}
