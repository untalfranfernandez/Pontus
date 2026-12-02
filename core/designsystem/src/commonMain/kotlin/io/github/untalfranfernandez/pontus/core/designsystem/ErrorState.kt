package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import pontus.core.designsystem.generated.resources.Res
import pontus.core.designsystem.generated.resources.ic_error

/** [EmptyState] layout with a red-tinted tile and a primary Retry button. The Retry text is its label (D11). */
@Composable
fun ErrorState(
    title: String,
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StateLayout(
        StateTile(
            Res.drawable.ic_error,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        ),
        title,
        message,
        modifier,
    ) {
        PrimaryButton(retryLabel, onRetry)
    }
}
