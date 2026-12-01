plugins {
    id("pontus.kmp.jvm.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.test)
        }
    }
}
