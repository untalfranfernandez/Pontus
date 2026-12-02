package io.github.untalfranfernandez.pontus

import androidx.lifecycle.ViewModel
import io.github.untalfranfernandez.pontus.vendor.opensea.openSeaFixtureModule
import io.github.untalfranfernandez.pontus.vendor.opensea.openSeaModule
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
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

/** Binds the chosen [Vendor] and the `HoldingsSource` behind it. */
fun vendorModules(vendor: Vendor): List<Module> =
    listOf(
        module { single { vendor } },
        when (vendor) {
            Vendor.Live -> openSeaModule(OPEN_SEA_API_KEY)
            Vendor.Fixture -> openSeaFixtureModule()
        },
    )

/** Starts the single Koin graph; called once from each platform entry point. */
fun initKoin(vendor: Vendor = Vendor.Live) {
    startKoin { modules(listOf(appModule) + vendorModules(vendor)) }
}

/**
 * Platform entry point: [vendor] is the raw launch value (`--vendor=` on iOS, the `vendor` intent extra on Android).
 * Does nothing when Koin already runs, so the first launch decides the vendor for the process.
 */
fun initKoinOnce(vendor: String?) {
    val parsed = Vendor.parse(vendor) // before the guard, so an unknown value always fails fast
    if (KoinPlatform.getKoinOrNull() == null) initKoin(parsed)
}
