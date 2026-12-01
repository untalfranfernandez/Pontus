import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("com.android.lint")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

kotlin {
    iosArm64()
    iosSimulatorArm64()
    android {
        namespace = "io.github.untalfranfernandez.pontus" + project.path.replace(':', '.').replace('-', '_')
        compileSdk {
            version =
                release(
                    libs
                        .findVersion("android-compileSdk")
                        .get()
                        .requiredVersion
                        .toInt(),
                ) {
                    minorApiLevel =
                        libs
                            .findVersion("android-compileSdkMinor")
                            .get()
                            .requiredVersion
                            .toInt()
                }
        }
        lint {
            warningsAsErrors = true
            disable += setOf("AndroidGradlePluginVersion", "NewerVersionAvailable", "GradleDependency")
        }
        minSdk =
            libs
                .findVersion("android-minSdk")
                .get()
                .requiredVersion
                .toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }
    targets.withType<KotlinNativeTarget>().configureEach {
        // partial linkage runs at link time, so the flag belongs on the binaries, not the compile tasks
        binaries.configureEach {
            freeCompilerArgs += "-Xpartial-linkage-loglevel=ERROR"
        }
    }
    sourceSets {
        commonTest.dependencies {
            implementation(libs.findLibrary("kotlin-test").get())
            implementation(libs.findLibrary("kotlinx-coroutines-test").get())
        }
    }
}
