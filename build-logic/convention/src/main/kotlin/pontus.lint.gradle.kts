import io.gitlab.arturbosch.detekt.Detekt

// Applied to every project from the root build: ktlint via Spotless, detekt with Compose rules.
plugins {
    id("com.diffplug.spotless")
    id("io.gitlab.arturbosch.detekt")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint(libs.findVersion("ktlint").get().requiredVersion)
    }
    kotlinGradle {
        target("*.kts")
        if (project == rootProject) target("settings.gradle.kts", "build-logic/**/*.kts")
        targetExclude("**/build/**")
        ktlint(libs.findVersion("ktlint").get().requiredVersion)
    }
}

detekt {
    toolVersion = libs.findVersion("detekt").get().requiredVersion
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    autoCorrect = true
    ignoreFailures = false
    // KMP source sets are not under src/main/kotlin, so point detekt at every src/*/kotlin.
    source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") })
}

dependencies {
    "detektPlugins"(libs.findLibrary("detekt-composeRules").get())
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "11"
    reports.html.required.set(false)
}

// Fix first, then fail on anything left.
tasks.named("detekt") { mustRunAfter("spotlessApply") }
