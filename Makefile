GRADLE := ./gradlew --console=plain -q
ADB ?= adb
RELEASE_APK := app/build/outputs/apk/release/app-release.apk
RELEASE_AAB := app/build/outputs/bundle/release/app-release.aab
ENV_FILE ?= .env
WITH_KEY := set -a && . $(abspath $(ENV_FILE)) && set +a &&
VERSION := $(shell sed -n 's/.*versionName = "\(.*\)"/\1/p' app/build.gradle.kts)

.PHONY: help build test lint check-key release apk aab install publish clean ci

help:
	@echo "make build    debug APK"
	@echo "make test     unit and UI tests"
	@echo "make lint     Android lint"
	@echo "make release  optimized release APK"
	@echo "make apk      release APK copied to apk/dotline.apk"
	@echo "make aab      release App Bundle for Google Play copied to apk/dotline.aab"
	@echo "make install  release APK onto a connected phone (ADB=\"adb -P 5039\" to change adb)"
	@echo "make publish  signed APK as GitHub release v$(VERSION)"
	@echo "make ci       everything the CI pipeline runs: lint and tests"
	@echo "make clean    remove build outputs"

build:
	$(GRADLE) assembleDebug

test:
	$(GRADLE) testDebugUnitTest

lint:
	$(GRADLE) lintDebug

check-key:
	@test -f $(ENV_FILE) || { echo "Missing $(ENV_FILE): copy .env.example to .env and fill in your release key"; exit 1; }
	@$(WITH_KEY) test -n "$$DOTLINE_KEYSTORE" -a -f "$$DOTLINE_KEYSTORE" || { echo "DOTLINE_KEYSTORE in $(ENV_FILE) must point to your release keystore file"; exit 1; }

release: check-key
	$(WITH_KEY) $(GRADLE) assembleRelease

apk: release
	mkdir -p apk
	cp $(RELEASE_APK) apk/dotline.apk

aab: check-key
	$(WITH_KEY) $(GRADLE) bundleRelease
	mkdir -p apk
	cp $(RELEASE_AAB) apk/dotline.aab

install: release
	$(ADB) install -r $(RELEASE_APK)

publish: apk
	gh release create v$(VERSION) apk/dotline.apk --target $$(git rev-parse HEAD) --title "Dotline $(VERSION)" --generate-notes

clean:
	$(GRADLE) clean

ci: lint test
