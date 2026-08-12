# Australian Android Call Filter Task Breakdown

## Source Plan
- `docs/australian-android-call-filter-plan.md`

## Execution Notes
- Build with CI because the authoring environment lacks Android Gradle tooling.
- Keep the app local-only: no Internet permission, backend, telemetry, ads, or broad Android permissions.
- Every screening error must fail open.

### Task 1: Repository and Android skeleton
**Goal:** Create a public GitHub repo with Android app structure, manifest, Gradle files, README, CI and release workflows.
**Inputs:** Application plan.
**Outputs:** Buildable Android project skeleton.
**Files/Areas:** `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `.github/workflows/*`, `README.md`.
**Acceptance:** CI starts on push; manifest contains no Internet permission and declares the call screening service.
**Risk:** Medium — Gradle is only verified in CI.
**Effort:** M
**Suggested owner:** Hermes/Coder
**Dependencies:** None.

### Task 2: Domain normalisation, validation and matching
**Goal:** Implement deterministic AU number normalisation, prefix canonicalisation, duplicate rejection, broad-rule warnings and exact/prefix matching.
**Inputs:** Task 1.
**Outputs:** Pure Kotlin domain layer with unit tests.
**Files/Areas:** `domain/*`, `app/src/test/.../domain/*`.
**Acceptance:** Unit tests cover AU mobile/landline, E.164 international, prefix wildcard stripping, invalid prefixes, duplicates, broad warnings, exact matches and prefix matches.
**Risk:** Medium — prefix handling is custom because libphonenumber only handles complete numbers.
**Effort:** M
**Suggested owner:** Coder
**Dependencies:** Task 1.

### Task 3: Local persistence and settings
**Goal:** Add Room entities/DAOs/database/repository and DataStore settings for private-number blocking and history retention.
**Inputs:** Task 2.
**Outputs:** Local data layer, bounded history insert/cleanup, observable rules/settings.
**Files/Areas:** `data/*`, `settings/*`.
**Acceptance:** CI compiles Room/KSP and tests still pass.
**Risk:** Medium — Room schema/export and KSP config must compile in CI.
**Effort:** M
**Suggested owner:** Coder
**Dependencies:** Task 2.

### Task 4: CallScreeningService decision path
**Goal:** Implement fail-open incoming call screening using local rules and settings.
**Inputs:** Tasks 2-3.
**Outputs:** `CallScreeningServiceImpl` that normalises caller number, matches enabled rules, optionally blocks private callers, records blocked history, and always allows on exceptions.
**Files/Areas:** `screening/CallScreeningServiceImpl.kt`, manifest.
**Acceptance:** Service has no network path, no foreground service, no boot receiver, no runtime phone/contact permissions, and fail-open catch around screening.
**Risk:** High — requires physical-device verification for Android/OEM behaviour.
**Effort:** M
**Suggested owner:** Coder + Reasoner review
**Dependencies:** Task 3.

### Task 5: Compose onboarding and rule-management UI
**Goal:** Provide a simple Compose UI for role request, adding/editing/deleting/toggling rules, history and settings.
**Inputs:** Tasks 2-4.
**Outputs:** Functional personal app UI over repository/settings.
**Files/Areas:** `MainActivity.kt`, `ui/*`.
**Acceptance:** User can request call-screening role, add an exact or prefix rule, see validation/warnings, toggle/delete rules, view history, and change settings.
**Risk:** Medium — role request must be tested on device.
**Effort:** M
**Suggested owner:** Coder
**Dependencies:** Task 4.

### Task 6: Release signing and integrity hardening
**Goal:** Finalise signed release pipeline and operator docs.
**Inputs:** Tasks 1-5, human-provided GitHub Actions signing secrets.
**Outputs:** Tag-triggered signed APK release with checksum.
**Files/Areas:** `.github/workflows/release.yml`, `README.md`.
**Acceptance:** Pushing `v1.0.0` runs tests/lint, builds signed APK, publishes APK and SHA-256 checksum.
**Risk:** Medium — human must provide persistent keystore secrets.
**Effort:** S
**Suggested owner:** Hermes + Human
**Dependencies:** Task 5.

### Task 7: Physical-device acceptance pass
**Goal:** Verify real Android call-screening behaviour on target device.
**Inputs:** Built APK.
**Outputs:** Manual test report covering foreground/background/killed/locked/reboot/battery saver/DND/exact/prefix/private/contact/international/role removal/upgrade/force-stop.
**Acceptance:** Failures are documented as GitHub issues or fixed before personal production use.
**Risk:** High — cannot be fully automated from CI.
**Effort:** M
**Suggested owner:** Human + Reasoner review
**Dependencies:** Task 6.
