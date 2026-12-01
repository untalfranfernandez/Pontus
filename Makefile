# lint: T2, screenshots: T9. Everything else runs here.
GRADLE := ./gradlew

.PHONY: verify verify-ios lint test test-ios screenshots-record screenshots-verify

test:
	$(GRADLE) jvmTest testAndroidHostTest

test-ios:
	$(GRADLE) iosSimulatorArm64Test

verify: lint test

verify-ios: test-ios
	$(GRADLE) :shared:linkDebugFrameworkIosSimulatorArm64

lint screenshots-record screenshots-verify:
	@echo "$@: stub, nothing to run yet"
