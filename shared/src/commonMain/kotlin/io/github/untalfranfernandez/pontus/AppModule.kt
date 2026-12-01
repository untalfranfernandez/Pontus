package io.github.untalfranfernandez.pontus

import androidx.lifecycle.ViewModel
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel
import kotlin.random.Random

// Placeholders: T13-T16 replace these with real feature ViewModels.
abstract class PlaceholderViewModel(
    val platform: Platform,
) : ViewModel() {
    val instanceId = Random.nextLong()
}

class SearchViewModel(
    platform: Platform,
) : PlaceholderViewModel(platform)

class WalletViewModel(
    platform: Platform,
) : PlaceholderViewModel(platform)

class NftDetailViewModel(
    platform: Platform,
) : PlaceholderViewModel(platform)

val appModule =
    module {
        single<Platform> { getPlatform() }
        viewModel<SearchViewModel>()
        viewModel<WalletViewModel>()
        viewModel<NftDetailViewModel>()
    }

/** Starts the single Koin graph; called once from each platform entry point. */
fun initKoin() {
    startKoin { modules(appModule) }
}
