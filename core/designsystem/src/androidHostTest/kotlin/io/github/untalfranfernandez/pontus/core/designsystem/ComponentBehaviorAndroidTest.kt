package io.github.untalfranfernandez.pontus.core.designsystem

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// wider than the 320dp default so the 360.dp golden box is not clipped
@Config(qualifiers = "w400dp-h900dp")
class ComponentBehaviorAndroidTest : ComponentBehaviorTests()
