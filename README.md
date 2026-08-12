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
