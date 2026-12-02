package io.github.untalfranfernandez.pontus.core.designsystem

/** Records or verifies the golden of scene [name] on this platform; implemented per platform's capture library. */
expect fun captureGolden(
    name: String,
    darkTheme: Boolean,
    fontScale: Float = 1f,
)

/** Light and dark goldens of the scene with the same name. */
fun captureGoldens(name: String) {
    captureGolden(name, darkTheme = false)
    captureGolden(name, darkTheme = true)
}

/** Criterion 4 golden: light theme at 200% font scale. */
fun captureDoubleFontScaleGolden(name: String) {
    captureGolden(name, darkTheme = false, fontScale = DOUBLE_FONT_SCALE)
}
