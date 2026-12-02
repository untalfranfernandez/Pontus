package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import pontus.core.designsystem.generated.resources.Res
import pontus.core.designsystem.generated.resources.ic_copy

private const val SHORTEN_ABOVE = 10
private const val HEAD = 6
private const val TAIL = 4

/** "0xd8dA6BF2…A96045" becomes "0xd8dA…6045"; input of 10 characters or fewer is returned unchanged. */
internal fun shortAddress(address: String): String =
    if (address.length <= SHORTEN_ABOVE) address else address.take(HEAD) + "…" + address.takeLast(TAIL)

/** Truncated mono address. [onCopy] null hides the copy button; the screen owns the clipboard (D7). */
@Composable
fun AddressText(
    address: String,
    copyContentDescription: String,
    onCopy: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PontusSpacing.xs),
    ) {
        Text(
            shortAddress(address),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = pontusMonoFontFamily()),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (onCopy != null) PontusIconButton(Res.drawable.ic_copy, copyContentDescription, onCopy)
    }
}
