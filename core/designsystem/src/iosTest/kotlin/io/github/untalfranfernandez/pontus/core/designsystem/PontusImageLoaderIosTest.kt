package io.github.untalfranfernandez.pontus.core.designsystem

import coil3.PlatformContext
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class PontusImageLoaderIosTest {
    @Test
    fun pngSvgAnd404() = runTest { assertImageLoaderResults(PlatformContext.INSTANCE) }
}
