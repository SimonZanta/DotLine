GRADLE := ./gradlew --console=plain -q
ADB ?= adb
RELEASE_APK := app/build/outputs/apk/release/app-release.apk

.PHONY: help build test lint release apk install clean ci

help:
	@echo "make build    debug APK"
	@echo "make test     unit and UI tests"
	@echo "make lint     Android lint"
	@echo "make release  optimized release APK"
	@echo "make apk      release APK copied to apk/dotline.apk"
	@echo "make install  release APK onto a connected phone (ADB=\"adb -P 5039\" to change adb)"
	@echo "make ci       everything the CI pipeline runs: lint, test, release"
	@echo "make clean    remove build outputs"

build:
	$(GRADLE) assembleDebug

test:
	$(GRADLE) testDebugUnitTest

lint:
	$(GRADLE) lintDebug

release:
	$(GRADLE) assembleRelease

apk: release
	mkdir -p apk
	cp $(RELEASE_APK) apk/dotline.apk

install: release
	$(ADB) install -r $(RELEASE_APK)

clean:
	$(GRADLE) clean

ci: lint test release
