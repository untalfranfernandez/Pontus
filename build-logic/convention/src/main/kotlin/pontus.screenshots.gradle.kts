import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest

// Roborazzi screenshot tests: Android host tests (Robolectric) and iOS simulator tests, one golden workflow.
// `-Pscreenshots=record` writes goldens, the default `verify` fails when more than 1% of pixels differ or a golden is missing.
plugins {
    id("pontus.cmp.feature")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val mode = providers.gradleProperty("screenshots").getOrElse("verify")
require(mode in setOf("record", "verify")) { "-Pscreenshots must be record or verify, was '$mode'" }

// Diff images go to a per-task directory so Android and iOS runs do not overwrite each other.
fun roborazziProperties(taskName: String) =
    mapOf(
        "roborazzi.test.$mode" to "true",
        "roborazzi.project.path" to projectDir.path,
        "roborazzi.output.dir" to ".",
        "roborazzi.compare.output.dir" to
            layout.buildDirectory
                .dir("outputs/roborazzi/$taskName")
                .get()
                .asFile.path,
    )

kotlin {
    sourceSets {
        getByName("androidHostTest").dependencies {
            listOf(
                "roborazzi",
                "robolectric",
                "compose-uiTestJunit4",
                "androidx-compose-uiTestManifest",
            ).forEach { implementation(libs.findLibrary(it).get()) }
        }
        iosTest.dependencies {
            implementation(libs.findLibrary("roborazzi-composeIos").get())
            implementation(libs.findLibrary("compose-uiTest").get())
        }
    }
}

tasks.withType<Test>().configureEach {
    systemProperties(roborazziProperties(name))
    // goldens live outside Gradle's inputs; always compare against the files on disk
    outputs.upToDateWhen { false }
}

tasks.withType<KotlinNativeSimulatorTest>().configureEach {
    // simctl forwards only SIMCTL_CHILD_-prefixed variables to the test process
    roborazziProperties(name).forEach { (key, value) -> environment("SIMCTL_CHILD_$key", value) }
    outputs.upToDateWhen { false }
}

// `./gradlew screenshotTests` selects this task in every module that applies the plugin, so Makefile needs no module list.
tasks.register("screenshotTests") {
    group = "verification"
    description = "Runs the screenshot tests of this module on Android and iOS."
    dependsOn("testAndroidHostTest", "iosSimulatorArm64Test")
}
