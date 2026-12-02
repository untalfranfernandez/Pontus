plugins {
    id("pontus.kmp.jvm.library")
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler) // the CMP plugin requires it; no Compose code in this module
}

kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            api(project(":core:network"))
            api(libs.koin.core)
            implementation(libs.compose.runtime) // required by the Compose compiler plugin
            implementation(libs.compose.components.resources)
            implementation(libs.ktor.client.mock)
        }
    }
}
