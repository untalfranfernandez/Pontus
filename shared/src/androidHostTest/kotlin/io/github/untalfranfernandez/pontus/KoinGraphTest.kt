package io.github.untalfranfernandez.pontus

import org.koin.test.verify.verify
import kotlin.test.Test

class KoinGraphTest {
    @Test
    fun appModuleGraphIsComplete() {
        appModule.verify()
    }
}
