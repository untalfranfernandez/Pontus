plugins {
    id("pontus.kmp.jvm.library")
}

kotlin {
    sourceSets {
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
