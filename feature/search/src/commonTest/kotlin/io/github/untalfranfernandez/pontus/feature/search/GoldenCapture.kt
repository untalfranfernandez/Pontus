package io.github.untalfranfernandez.pontus.feature.search

// shortcut: golden helpers are copied from core:designsystem's test source sets,
// move them to a shared test module when a third module needs goldens.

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

/** Font-scale golden (issue #14): light theme at 200% font scale. */
fun captureDoubleFontScaleGolden(name: String) {
    captureGolden(name, darkTheme = false, fontScale = 2f)
}
