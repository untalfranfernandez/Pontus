import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

kotlin {
    iosArm64()
    iosSimulatorArm64()
    android {
        namespace = "io.github.untalfranfernandez.pontus" + project.path.replace(':', '.').replace('-', '_')
        compileSdk {
            version = release(libs.findVersion("android-compileSdk").get().requiredVersion.toInt()) {
                minorApiLevel = libs.findVersion("android-compileSdkMinor").get().requiredVersion.toInt()
            }
        }
        minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }
}
