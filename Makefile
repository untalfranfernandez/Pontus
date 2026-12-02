# Everything runs here. Screenshot goldens change only through screenshots-record.
GRADLE := ./gradlew

.PHONY: verify verify-ios lint test test-ios screenshots-record screenshots-verify hooks

test:
	$(GRADLE) jvmTest testAndroidHostTest

test-ios:
	$(GRADLE) iosSimulatorArm64Test

verify: lint test

verify-ios: test-ios
	$(GRADLE) :shared:linkDebugFrameworkIosSimulatorArm64

# Apply fixes first (SwiftLint --fix, Spotless/ktlint), then fail on anything left (SwiftLint, detekt with autoCorrect, Android Lint).
lint:
	@command -v swiftlint >/dev/null || { echo "swiftlint not found: brew install swiftlint" >&2; exit 1; }
	swiftlint --fix --quiet iosApp
	$(GRADLE) spotlessApply
	swiftlint lint --strict iosApp
	$(GRADLE) --continue detekt lint

# shortcut: module list is hard-coded, register a screenshots task in the plugin when a third module applies it
SCREENSHOT_TASKS := :core:designsystem:testAndroidHostTest :core:designsystem:iosSimulatorArm64Test \
	:feature:wallet:testAndroidHostTest :feature:wallet:iosSimulatorArm64Test

# Writes the goldens on this Mac (arm64) for Android and iOS.
screenshots-record:
	$(GRADLE) --continue -Pscreenshots=record $(SCREENSHOT_TASKS)

screenshots-verify:
	$(GRADLE) --continue $(SCREENSHOT_TASKS)

hooks:
	install -m 755 scripts/pre-commit "$$(git rev-parse --git-path hooks)/pre-commit"
