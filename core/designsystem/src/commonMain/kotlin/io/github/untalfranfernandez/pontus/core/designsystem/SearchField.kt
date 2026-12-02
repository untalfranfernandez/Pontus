package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import pontus.core.designsystem.generated.resources.Res
import pontus.core.designsystem.generated.resources.ic_clear
import pontus.core.designsystem.generated.resources.ic_search

private val FieldHeight = 48.dp
private val LeadingIconSize = 20.dp
private val ErrorBorder = 1.dp

/**
 * Pill search field. The clear button appears when [value] is not empty and sets it to "".
 * [isError] draws an error outline; [onGo], when set, makes the keyboard action "Go"
 * (ASCII, no autocorrect) and runs on it.
 */
@Suppress("LongParameterList") // flat like TokenRow
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearContentDescription: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onGo: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val fieldShape = RoundedCornerShape(PontusRadius.field)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions =
            if (onGo == null) {
                KeyboardOptions.Default
            } else {
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Go,
                )
            },
        keyboardActions = KeyboardActions(onGo = { onGo?.invoke() }),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { innerTextField ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(FieldHeight)
                    .clip(fieldShape)
                    .background(colors.surfaceVariant)
                    .then(if (isError) Modifier.border(ErrorBorder, colors.error, fieldShape) else Modifier)
                    .padding(start = PontusSpacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(Res.drawable.ic_search),
                    null,
                    Modifier.size(LeadingIconSize),
                    colors.onSurfaceVariant,
                )
                Spacer(Modifier.width(PontusSpacing.s))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    innerTextField()
                }
                if (value.isNotEmpty()) {
                    PontusIconButton(Res.drawable.ic_clear, clearContentDescription, { onValueChange("") })
                }
            }
        },
    )
}
