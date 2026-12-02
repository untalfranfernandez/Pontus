plugins {
    id("pontus.screenshots")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:domain"))
            api(libs.androidx.lifecycle.viewmodelCompose)
            implementation(project(":core:designsystem"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.compose.uiTest)
        }
    }
}
