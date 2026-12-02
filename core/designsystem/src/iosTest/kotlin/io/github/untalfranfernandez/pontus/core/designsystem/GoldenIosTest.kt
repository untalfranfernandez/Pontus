package io.github.untalfranfernandez.pontus.core.designsystem

import kotlin.test.Test

class GoldenIosTest {
    @Test
    fun typeLight() = captureGolden("type", darkTheme = false) { TypeScene() }

    @Test
    fun typeDark() = captureGolden("type", darkTheme = true) { TypeScene() }
}
