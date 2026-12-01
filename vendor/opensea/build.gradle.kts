plugins {
    id("pontus.kmp.jvm.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            implementation(project(":core:network"))
            implementation(libs.koin.core)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
    }
}
