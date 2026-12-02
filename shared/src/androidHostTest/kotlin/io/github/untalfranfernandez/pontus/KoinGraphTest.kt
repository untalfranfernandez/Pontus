package io.github.untalfranfernandez.pontus

import io.github.untalfranfernandez.pontus.core.data.HoldingsRepository
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

class KoinGraphTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun appModuleGraphIsCompleteForBothVendors() {
        Vendor.entries.forEach { vendor ->
            module { includes(listOf(appModule) + vendorModules(vendor)) }.verify()
            // the HoldingsSource binding is looked up at runtime, out of verify()'s sight
            val app = koinApplication { modules(listOf(appModule) + vendorModules(vendor)) }
            try {
                app.koin.get<HoldingsRepository>()
            } finally {
                app.close()
            }
        }
    }
}
