# screenshots: T9. Everything else runs here.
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

screenshots-record screenshots-verify:
	@echo "$@: stub, nothing to run yet"

hooks:
	install -m 755 scripts/pre-commit "$$(git rev-parse --git-path hooks)/pre-commit"
