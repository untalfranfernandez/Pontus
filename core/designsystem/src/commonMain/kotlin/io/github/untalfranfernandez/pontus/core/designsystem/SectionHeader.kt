package io.github.untalfranfernandez.pontus.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        title,
        modifier
            .fillMaxWidth()
            .padding(horizontal = PontusSpacing.l, vertical = PontusSpacing.m)
            .semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
}
