package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val TabHeight = 48.dp
private val UnderlineHeight = 2.dp

/**
 * Text tabs: the active tab is ink with a 2.dp underline, never blue. Each tab's text is its label.
 * shortcut: no horizontal scroll (a scroll container blanks the Android Robolectric golden), tabs past the width are
 * clipped; add scrolling when a screen needs more than a few tabs.
 */
@Composable
fun UnderlineTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Row(Modifier.selectableGroup()) {
            tabs.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    Modifier
                        .heightIn(min = TabHeight)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .drawBehind {
                            if (selected) {
                                val height = UnderlineHeight.toPx()
                                drawRect(colors.onSurface, Offset(0f, size.height - height), Size(size.width, height))
                            }
                        }.padding(horizontal = PontusSpacing.l),
                ) {
                    Text(
                        label,
                        Modifier.align(Alignment.Center).padding(vertical = PontusSpacing.m),
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else null,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
    }
}
