package io.github.untalfranfernandez.pontus.feature.search

import androidx.compose.runtime.Composable

private const val VALID_INPUT = "0x14c8959f87ae2daef4161dbb667e4000244d9ccc"

@Composable
fun GoldenScene(name: String) {
    val input =
        when (name) {
            "search_empty" -> ""
            "search_invalid" -> "0x123"
            "search_valid", "search_valid_font2x" -> VALID_INPUT
            else -> error("unknown golden scene $name")
        }
    SearchContent(searchUiState(input), {}, {}, {})
}
