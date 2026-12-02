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
const val LONG_NAME = "Extraordinarily long collectible name 40"
const val LONG_AMOUNT = "123456.789012 ETH"
const val LONG_FIAT = "$1,234,567.89"
private val CardWidth = 168.dp
private val Pad = 16.dp

/** Scene shown by the golden named [name]; the same scenes run on Android and iOS. */
@Composable
fun GoldenScene(
    name: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        when (name) {
            "type", "icons", "chain_badge", "buttons", "identicon" -> FoundationScene(name)
            "search_field_empty", "search_field_filled", "underline_tabs", "address_text" -> InputScene(name)
            "token_row", "token_row_no_fiat", "token_row_font2x", "skeleton_row" -> RowScene(name)
            "nft_card", "nft_card_font2x", "skeleton_card" -> CardScene(name)
            else -> StateScene(name)
        }
    }
}

@Composable
private fun FoundationScene(name: String) {
    when (name) {
        "type" -> TypeScene()
        "icons" -> IconsScene()
        "chain_badge" -> ChainBadgeScene()
        "buttons" -> ButtonsScene()
        else -> IdenticonScene()
    }
}

@Composable
private fun InputScene(name: String) {
    when (name) {
        "search_field_empty" -> SearchField("", {}, "Search OpenSea", "Clear", Modifier.padding(Pad))
        "search_field_filled" -> SearchField("vitalik.eth", {}, "Search OpenSea", "Clear", Modifier.padding(Pad))
        "underline_tabs" -> UnderlineTabs(listOf("Tokens", "NFTs", "Activity"), 0, {})
        else -> AddressText(SAMPLE_ADDRESS, "Copy address", {}, Modifier.padding(Pad))
    }
}

@Composable
private fun RowScene(name: String) {
    when (name) {
        "token_row" -> TokenRow("Ether", "0.0047 ETH", "\$14.55", AssetImage(null, "ethereum"))
        "token_row_no_fiat" -> TokenRow("Mystery token", "1200 MYS", null, AssetImage(null, "unknown-chain"))
        "token_row_font2x" -> TokenRow(LONG_NAME, LONG_AMOUNT, LONG_FIAT, AssetImage(null, "polygon"))
        else -> SkeletonRow()
    }
}

@Composable
private fun CardScene(name: String) {
    Box(Modifier.padding(Pad).width(CardWidth)) {
        when (name) {
            "nft_card" -> NftCard("Renga #6771", "Renga", null, "base")
            "nft_card_font2x" -> NftCard(LONG_NAME, "Renga", null, "optimism")
            else -> SkeletonCard()
        }
    }
}

@Composable
private fun StateScene(name: String) {
    when (name) {
        "empty_state" -> EmptyState("No results found", "Try another address.", Modifier, "Clear search", {})
        "error_state" -> ErrorState("Something went wrong", "We could not load this wallet.", "Retry", {})
        "section_header" -> SectionHeader("Tokens")
        else -> error("unknown golden scene \$name")
    }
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
