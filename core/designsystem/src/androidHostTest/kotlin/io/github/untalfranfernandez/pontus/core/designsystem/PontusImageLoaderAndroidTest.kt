package io.github.untalfranfernandez.pontus.core.designsystem

import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PontusImageLoaderAndroidTest {
    @Test
    fun pngSvgAnd404() = runTest { assertImageLoaderResults(RuntimeEnvironment.getApplication()) }
}
