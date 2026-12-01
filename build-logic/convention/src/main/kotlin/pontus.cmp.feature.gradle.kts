plugins {
    id("pontus.kmp.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

kotlin {
    android {
        withHostTest {
            isIncludeAndroidResources = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            listOf(
                "compose-runtime",
                "compose-foundation",
                "compose-material3",
                "compose-ui",
                "compose-components-resources",
                "compose-uiToolingPreview",
            ).forEach { implementation(libs.findLibrary(it).get()) }
        }
    }
}
