package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val GRID = 5
private const val HALF = 3
private const val FNV_OFFSET = 2166136261u
private const val FNV_PRIME = 16777619u
private const val HUES = 360u
private const val HUE_SHIFT = GRID * HALF
private const val SATURATION = 0.55f
private const val VALUE = 0.85f
private const val HALF_CELL = 0.5f
private val DefaultSize = 40.dp

/** 5x5 mirrored grid, [cells] row-major, plus a [hue] in 0..359. */
internal data class IdenticonPattern(
    val cells: List<Boolean>,
    val hue: Int,
)

/** FNV-1a 32-bit of the lowercased address: 15 bits fill the left 3 columns, the rest picks the hue. */
internal fun identiconPattern(address: String): IdenticonPattern {
    var hash = FNV_OFFSET
    address.lowercase().forEach { hash = (hash xor it.code.toUInt()) * FNV_PRIME }
    val cells =
        List(GRID * GRID) { index ->
            val row = index / GRID
            val column = index % GRID
            val source = if (column < HALF) column else GRID - 1 - column
            (hash shr (row * HALF + source)) and 1u == 1u
        }
    return IdenticonPattern(cells, ((hash shr HUE_SHIFT) % HUES).toInt())
}

@Composable
fun Identicon(
    address: String,
    modifier: Modifier = Modifier,
    size: Dp = DefaultSize,
) {
    val pattern = remember(address) { identiconPattern(address) }
    val color = Color.hsv(pattern.hue.toFloat(), SATURATION, VALUE)
    Canvas(modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        val cell = this.size.width / (GRID + 1)
        pattern.cells.forEachIndexed { index, filled ->
            if (filled) {
                val topLeft = Offset(cell * (index % GRID + HALF_CELL), cell * (index / GRID + HALF_CELL))
                drawRect(color, topLeft, Size(cell, cell))
            }
        }
    }
}
