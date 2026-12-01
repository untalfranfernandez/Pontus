This is a Kotlin Multiplatform project targeting Android, iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests from the command line:

- `make test` — JVM + Android host tests (inner loop)
- `make test-ios` — iOS simulator tests
- `make screenshots-record` — re-records the screenshot goldens (Android + iOS); the only way to change them, recorded on an arm64 Mac
- `make screenshots-verify` — compares screenshots against the goldens (also run by `make test` and `make test-ios`)
- `make verify` — lint + `make test`
- `make verify-ios` — `make test-ios` + the iOS framework link (needs `opensea.apiKey` in `local.properties`)

### Setting up a new git worktree

Local configuration such as `local.properties` (SDK path, `opensea.apiKey`) is git-ignored, so a fresh
`git worktree add` lacks it. From inside the new worktree run:

    ./scripts/worktree-setup.sh [--force]

It copies every git-ignored local-config file from the main worktree (keeping relative paths), skips regenerable
output (`build/`, `.gradle/`, `.kotlin/`, `.idea/`, `xcuserdata/`, `captures/`, `.cxx/`, `node_modules/`), prints what it
copied, and never overwrites an existing file unless `--force` is given. Re-running it is safe.

### App builds need an OpenSea API key

`:androidApp` build tasks and the iOS framework link fail with `add opensea.apiKey to local.properties` when the key
is missing. Library modules and their tests build without it.

### Linting

- `make lint` applies fixes (Spotless/ktlint, SwiftLint `--fix`), then fails on anything left: detekt, SwiftLint `--strict`, and Android Lint on `androidApp` and every KMP module. It needs `opensea.apiKey` in `local.properties`, because `:androidApp:lint` triggers the key check.
- `make hooks` installs a pre-commit hook that formats staged Kotlin files (the hooks dir is shared by all worktrees).

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
