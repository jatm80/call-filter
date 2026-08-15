# Australian Call Filter

Australian Call Filter is an open source Android app that helps you block unwanted calls from Australian numbers. Create exact number or prefix rules and keep your rules and call history on your device.

## Features

* Built with Kotlin and Jetpack Compose
* Supports Android 10 and later
* Uses Android's `CallScreeningService`
* Stores rules and settings on the device with Room and DataStore
* Normalises complete numbers with libphonenumber
* Includes no account, backend, analytics, advertising, telemetry, WebView, or Internet permission

## Development

GitHub Actions builds, tests, and lints the project on Ubuntu. CI is the build authority because this repository does not include a Gradle wrapper or Android SDK.

## Contributing

Contributions are welcome. Please open an issue to discuss significant changes before starting work. For a code change, fork the repository, create a focused branch, make and test your change, then open a pull request against `main`.

Keep pull requests small and clearly describe the problem, the change, and how you tested it. Do not include secrets, personal call data, or generated release files.

## Release signing

Pushing a `v*` tag starts the release workflow. Before the first release, create a protected GitHub Actions environment named `release`. Store the signing secrets in that environment, require approval from a release maintainer, and allow only protected `v*` tags. Restrict creation and updates of `v*` tags to release maintainers.

Configure these environment secrets:

* `ANDROID_KEYSTORE_BASE64`: Base64 encoded release keystore
* `ANDROID_KEYSTORE_PASSWORD`: Keystore password
* `ANDROID_KEY_ALIAS`: Signing key alias
* `ANDROID_KEY_PASSWORD`: Signing key password

The workflow runs tests and lint, builds the signed APK, and publishes `call-filter-<version>.apk` with its SHA 256 checksum to GitHub Releases.

## Before release

Install the signed APK on a physical device and confirm the following:

* The call screening role can be enabled and removed.
* Exact number and prefix rules block matching Australian calls only.
* Private and unknown callers follow the selected setting.
* Disabled rules do not block calls.
* Call history is recorded only when enabled and can be cleared.
* Calls are allowed if the role is removed, the app is updated or stopped, battery saver restricts it, or the device is locked or restarted.
* Device specific behaviour for Do Not Disturb, contacts, and international calls is recorded in GitHub issues.
