# Australian Call Filter

A local-only Android call screening app for personal Australian exact-number and prefix blocking.

## Properties

- Kotlin + Jetpack Compose
- Android 10+ / API 29+
- Uses Android `CallScreeningService`
- Room for rules/history, DataStore for settings
- libphonenumber for complete-number normalisation
- No backend, account, analytics, ads, telemetry, WebView, or Internet permission

## Development note

This repository is intentionally scaffolded so GitHub Actions runs Gradle on Ubuntu. The initial local authoring environment did not include a Gradle wrapper or Android SDK, so CI is the compile/test authority.

## Release signing

Tag pushes matching `v*` run the release workflow. Before the first release, create a protected GitHub Actions environment named `release`, place the signing secrets in that environment, require a release maintainer's approval, and configure deployment rules to allow only protected `v*` tags. Protect the `v*` tag pattern so only release maintainers can create or update release tags. To publish a signed APK, configure these environment secrets:

- `ANDROID_KEYSTORE_BASE64`: base64-encoded release keystore file
- `ANDROID_KEYSTORE_PASSWORD`: keystore password
- `ANDROID_KEY_ALIAS`: signing key alias
- `ANDROID_KEY_PASSWORD`: signing key password

The release job runs tests and lint, builds `assembleRelease`, then uploads both `call-filter-<version>.apk` and `call-filter-<version>.apk.sha256` to the GitHub release.

## Physical device acceptance checklist

Before personal production use, sideload the signed APK and verify:

- Role request grants and removes Android call-screening role correctly.
- Exact blocked Australian mobile and landline numbers are rejected.
- Prefix/range rules block matching callers and allow non-matching callers.
- Private/unknown callers follow the private-number setting.
- Disabled rules do not block.
- Blocked-call history records when enabled and stops recording when disabled.
- Calls fail open if the role is removed, the app is upgraded, force-stopped, battery-saver restricted, or the device is locked/rebooted.
- DND/contact/international/OEM-specific behaviour is documented as pass/fail notes or GitHub issues.
