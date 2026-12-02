package io.github.untalfranfernandez.pontus

import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

class KoinGraphTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun appModuleGraphIsCompleteForBothVendors() {
        Vendor.entries.forEach { vendor ->
            module { includes(listOf(appModule) + vendorModules(vendor)) }.verify()
        }
    }
}
