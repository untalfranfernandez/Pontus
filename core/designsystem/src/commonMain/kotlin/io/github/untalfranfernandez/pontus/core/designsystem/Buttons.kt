package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val ButtonHeight = 48.dp
private val TouchTarget = 48.dp
private val IconSize = 20.dp
private val ButtonShape = RoundedCornerShape(PontusRadius.button)
private val Hairline = 1.dp

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(onClick, modifier.heightIn(min = ButtonHeight), enabled = enabled, shape = ButtonShape) { Text(text) }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick,
        modifier.heightIn(min = ButtonHeight),
        enabled = enabled,
        shape = ButtonShape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) { Text(text) }
}

@Composable
fun PontusTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(onClick, modifier.heightIn(min = ButtonHeight), enabled = enabled, shape = ButtonShape) { Text(text) }
}

/** [contentDescription] is required: an icon-only button has no other label (D11). */
@Composable
fun PontusIconButton(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick, modifier.size(TouchTarget)) {
        Icon(painterResource(icon), contentDescription, Modifier.size(IconSize))
    }
}
