plugins {
    id("pontus.screenshots")
}

kotlin {
    android {
        androidResources {
            enable = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:data"))
            implementation(project(":core:designsystem"))
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
        getByName("androidHostTest").dependencies {
            implementation(project(":vendor:opensea"))
            implementation(libs.koin.core)
        }
    }
}

// Fixture UI tests leave Robolectric state that blanks the golden captures that follow in the same JVM
tasks.withType<Test>().configureEach { forkEvery = 1 }
