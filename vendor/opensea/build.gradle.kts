plugins {
    id("pontus.kmp.jvm.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            api(project(":core:network"))
            api(libs.koin.core)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
    }
}
