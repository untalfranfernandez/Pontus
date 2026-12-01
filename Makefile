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

# Apply fixes first (Spotless/ktlint, detekt autoCorrect, SwiftLint --fix, Android Lint), then fail on anything left.
lint:
	@command -v swiftlint >/dev/null || { echo "swiftlint not found: brew install swiftlint" >&2; exit 1; }
	swiftlint --fix --quiet iosApp
	swiftlint lint --strict iosApp
	$(GRADLE) spotlessApply detekt lint

screenshots-record screenshots-verify:
	@echo "$@: stub, nothing to run yet"

hooks:
	install -m 755 scripts/pre-commit "$$(git rev-parse --git-path hooks)/pre-commit"
