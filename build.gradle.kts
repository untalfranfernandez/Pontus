plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    id("pontus.lint") apply false
}

// Root-level lint wiring so every module (including androidApp) gets it.
// afterEvaluate: the plugin must apply after each module's own plugins (Android/KMP) have been applied.
allprojects { afterEvaluate { apply(plugin = "pontus.lint") } }
