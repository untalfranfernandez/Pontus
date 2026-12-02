package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

const val SAMPLE_ADDRESS = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045"

/** Every text style of the theme, so the `type` golden proves Inter and JetBrains Mono load. */
@Composable
fun TypeScene(modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    Column(modifier.padding(PontusSpacing.l), verticalArrangement = Arrangement.spacedBy(PontusSpacing.s)) {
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
