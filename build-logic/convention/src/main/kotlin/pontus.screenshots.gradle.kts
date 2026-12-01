import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest

// Roborazzi screenshot tests: Android host tests (Robolectric) and iOS simulator tests, one golden workflow.
// `-Pscreenshots=record` writes goldens, the default `verify` fails on any difference or missing golden.
plugins {
    id("pontus.cmp.feature")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val mode = providers.gradleProperty("screenshots").getOrElse("verify")
require(mode in setOf("record", "verify")) { "-Pscreenshots must be record or verify, was '$mode'" }
val roborazziProperties =
    mapOf(
        "roborazzi.test.$mode" to "true",
        "roborazzi.project.path" to projectDir.path,
        "roborazzi.output.dir" to ".",
        "roborazzi.compare.output.dir" to
            layout.buildDirectory
                .dir("outputs/roborazzi")
                .get()
                .asFile.path,
    )

kotlin {
    sourceSets {
        getByName("androidHostTest").dependencies {
            listOf(
                "roborazzi",
                "roborazzi-compose",
                "robolectric",
                "compose-uiTestJunit4",
                "androidx-compose-uiTestManifest",
                "kotlin-testJunit",
            ).forEach { implementation(libs.findLibrary(it).get()) }
        }
        iosSimulatorArm64Test.dependencies {
            implementation(libs.findLibrary("roborazzi-composeIos").get())
            implementation(libs.findLibrary("compose-uiTest").get())
        }
    }
}

tasks.withType<Test>().configureEach {
    systemProperties(roborazziProperties)
    // goldens live outside Gradle's inputs; always compare against the files on disk
    outputs.upToDateWhen { false }
}

tasks.withType<KotlinNativeSimulatorTest>().configureEach {
    // simctl forwards only SIMCTL_CHILD_-prefixed variables to the test process
    roborazziProperties.forEach { (key, value) -> environment("SIMCTL_CHILD_$key", value) }
    outputs.upToDateWhen { false }
}
