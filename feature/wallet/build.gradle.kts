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

// Without this, golden captures go blank when fixture tests share the JVM (3 of 6 runs failed); cause unknown
tasks.withType<Test>().configureEach { forkEvery = 1 }
