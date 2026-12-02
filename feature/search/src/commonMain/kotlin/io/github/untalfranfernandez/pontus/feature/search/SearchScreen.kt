package io.github.untalfranfernandez.pontus.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.untalfranfernandez.pontus.core.designsystem.AddressText
import io.github.untalfranfernandez.pontus.core.designsystem.Identicon
import io.github.untalfranfernandez.pontus.core.designsystem.PontusSpacing
import io.github.untalfranfernandez.pontus.core.designsystem.PrimaryButton
import io.github.untalfranfernandez.pontus.core.designsystem.SearchField
import io.github.untalfranfernandez.pontus.core.designsystem.SectionHeader
import io.github.untalfranfernandez.pontus.core.domain.SampleWallet

private val MIN_ROW_HEIGHT = 48.dp

/** [onNavigate] receives the lowercase address of the Wallet to open. */
@Composable
fun SearchScreen(
    onNavigate: (String) -> Unit,
    viewModel: SearchViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigate by rememberUpdatedState(onNavigate)
    LaunchedEffect(viewModel) { viewModel.navigation.collect { currentOnNavigate(it) } }
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        SearchContent(
            state,
            viewModel::onInputChange,
            viewModel::onSubmit,
            viewModel::onSampleWalletClick,
            Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun SearchContent(
    state: SearchUiState,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSampleWalletClick: (SampleWallet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val errorMessage = state.error?.let(::errorMessage)
    Column(
        modifier
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = PontusSpacing.l),
        verticalArrangement = Arrangement.spacedBy(PontusSpacing.m),
    ) {
        SectionHeader(SEARCH_TITLE)
        SearchField(
            value = state.input,
            onValueChange = onInputChange,
            placeholder = SEARCH_PLACEHOLDER,
            clearContentDescription = CLEAR_DESCRIPTION,
            modifier = Modifier.padding(horizontal = PontusSpacing.l).semantics { errorMessage?.let { error(it) } },
            isError = errorMessage != null,
            onGo = onSubmit,
        )
        if (errorMessage != null) {
            Text(
                errorMessage,
                Modifier.padding(horizontal = PontusSpacing.l),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        PrimaryButton(
            SUBMIT_LABEL,
            onSubmit,
            Modifier.fillMaxWidth().padding(horizontal = PontusSpacing.l),
            enabled = state.canSubmit,
        )
        SectionHeader(SAMPLE_WALLETS_TITLE)
        state.sampleWallets.forEach { SampleWalletRow(it) { onSampleWalletClick(it) } }
    }
}

@Composable
private fun SampleWalletRow(
    wallet: SampleWallet,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_ROW_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PontusSpacing.l, vertical = PontusSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PontusSpacing.m),
    ) {
        Identicon(wallet.address.value)
        Column {
            Text(wallet.label, style = MaterialTheme.typography.bodyLarge)
            AddressText(wallet.address.value, "", onCopy = null)
        }
    }
}
