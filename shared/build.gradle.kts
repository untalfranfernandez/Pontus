import java.util.Properties

plugins {
    id("pontus.cmp.feature")
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.koinCompiler)
    id("pontus.opensea.api.key.check")
}

kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    android {
        androidResources {
            enable = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
        }
        commonMain.dependencies {
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.navigation3.ui)
            implementation(project(":vendor:opensea"))
            implementation(project(":core:data"))
            implementation(project(":core:designsystem"))
            implementation(project(":feature:search"))
            implementation(project(":feature:wallet"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
            implementation(libs.koin.composeViewmodel)
        }
        iosTest.dependencies {
            implementation(libs.compose.uiTest)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.koin.test)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// The live key goes into the binary (the app calls OpenSea directly, ADR-0003); empty when missing so library builds work without it.
val generateOpenSeaApiKey =
    tasks.register("generateOpenSeaApiKey") {
        val localProperties =
            rootProject.layout.projectDirectory
                .file("local.properties")
                .asFile
        val outputDir = layout.buildDirectory.dir("generated/openSeaApiKey")
        inputs.files(localProperties).optional()
        outputs.dir(outputDir)
        doLast {
            val properties = Properties()
            if (localProperties.isFile) localProperties.inputStream().use { properties.load(it) }
            val key = properties.getProperty("opensea.apiKey").orEmpty().trim()
            require(key.none { it in "\"\\$\n" }) { "opensea.apiKey has characters that cannot go in a Kotlin string" }
            val file = outputDir.get().asFile.resolve("io/github/untalfranfernandez/pontus/OpenSeaApiKey.kt")
            file.parentFile.mkdirs()
            file.writeText("package io.github.untalfranfernandez.pontus\n\ninternal const val OPEN_SEA_API_KEY: String = \"$key\"\n")
        }
    }
kotlin.sourceSets.commonMain {
    kotlin.srcDir(generateOpenSeaApiKey)
}
