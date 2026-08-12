# Australian Android Call Filter - Application Plan

## 1. Purpose

Build a small, fast Android application for personal use that
automatically screens incoming calls and blocks them when they match a
locally configured rule.

The application supports:

-   Exact Australian phone numbers
-   Australian number prefixes/ranges
-   International numbers when entered explicitly in E.164 format
-   Optional blocking of private, withheld or unavailable callers
-   Local history of calls blocked by the application

The application is deliberately local-only. It has no backend, account,
analytics, advertising, telemetry, cloud API, caller reputation service
or persistent background process.

The primary design goal is:

> Allow the device owner to block an exact phone number or any number
> beginning with a chosen Australian prefix, reliably and with minimal
> Android permissions.

This is a complete personal application, not an MVP or a foundation for
a SaaS product.

------------------------------------------------------------------------

## 2. Design principles

-   Kotlin-native Android application
-   Android 10+ (`minSdk = 29`)
-   Jetpack Compose UI
-   `CallScreeningService` for incoming call decisions
-   Room/SQLite for rules and local block history
-   DataStore for small application settings
-   Australian phone-number behaviour by default
-   No root access
-   No foreground service
-   No permanent background process
-   No Internet permission
-   No backend
-   No authentication
-   No Play Store dependency
-   Fail open if screening logic encounters an unexpected error
-   Fast, deterministic local matching
-   Automated build, signing and GitHub release pipeline

------------------------------------------------------------------------

## 3. Australian phone-number model

The application is specifically designed around Australian numbering
conventions.

The default country is permanently or initially configured as:

``` text
AU
Country code: +61
```

Users should be able to enter numbers naturally in Australian domestic
format.

Examples:

``` text
Mobile:
0412 345 678
0412345678
+61 412 345 678
+61412345678

Sydney:
02 8123 4567
0281234567
+61 2 8123 4567
+61281234567

Melbourne:
03 9123 4567
+61 3 9123 4567
```

Complete numbers are stored internally in E.164 form:

``` text
0412 345 678  -> +61412345678
02 8123 4567  -> +61281234567
```

The UI may continue to display numbers in a familiar Australian format.

------------------------------------------------------------------------

## 4. Australian prefix/range rules

A prefix rule means "block every incoming number beginning with this
prefix".

The user can enter domestic prefixes naturally:

``` text
02 8*
03 9*
04 12*
07 31*
```

Internally these become canonical prefixes:

``` text
02 8*  -> +6128
03 9*  -> +6139
04 12* -> +61412
07 31* -> +61731
```

The `*` is a UI convention only. It is not stored in the database.

For example:

``` text
Rule:
02 8*

Stored:
+6128

Matches:
02 8123 4567
02 8555 1234
+61 2 8999 9999

Does not match:
02 9123 4567
03 8123 4567
```

This provides range filtering without introducing a separate
numeric-range implementation.

------------------------------------------------------------------------

## 5. Australian area codes

The application should understand common Australian geographic prefixes
so that local input is predictable.

``` text
02 - NSW and ACT, plus some border areas
03 - Victoria and Tasmania, plus some border areas
07 - Queensland, plus some border areas
08 - South Australia, Western Australia and Northern Territory
04 - Mobile services
```

The application must not assume that every number matching these broad
prefixes is necessarily a normal geographic or mobile service. Matching
remains purely based on the number presented by Android.

The application should not attempt to maintain its own authoritative
Australian numbering allocation database. Its purpose is deterministic
user-defined filtering, not number classification.

------------------------------------------------------------------------

## 6. Number normalisation

Use `libphonenumber` for complete phone numbers.

A `NumberNormaliser` component owns all conversion logic.

For complete Australian numbers:

``` text
0412 345 678
    |
    v
+61412345678
```

``` text
02 8123 4567
    |
    v
+61281234567
```

Prefix input requires separate handling because an incomplete prefix is
not necessarily a valid telephone number.

For prefixes:

1.  Trim whitespace.
2.  Remove spaces, parentheses and hyphens.
3.  Remove a trailing `*`.
4.  Retain only digits and a valid leading `+`.
5.  If the value begins with Australian domestic `0`, replace that `0`
    with `+61`.
6.  If it already begins with `+61`, retain it.
7.  Store the canonical value without formatting.

Examples:

``` text
(02) 8*   -> +6128
02-8      -> +6128
0412*     -> +61412
+61 412*  -> +61412
```

Invalid or ambiguous input should be rejected before saving.

------------------------------------------------------------------------

## 7. Architecture

``` text
                    Android Telecom
                           |
                    Incoming call
                           |
                           v
                 CallScreeningService
                           |
                           v
                   Extract number
                           |
                           v
                  NumberNormaliser
                           |
                           v
                     RuleMatcher
                    /           \
               Exact           Prefix
                 |               |
                 +-------+-------+
                         |
                    Match found?
                    /          \
                  yes           no
                   |             |
                   v             v
                 BLOCK         ALLOW
```

Application components:

``` text
Jetpack Compose UI
        |
        v
RuleRepository
        |
        +-------------------+
        |                   |
        v                   v
 Room / SQLite          DataStore
        |
        v
CallScreeningService
        |
        v
NumberNormaliser
        |
        v
RuleMatcher
```

The UI and screening engine remain independent.

------------------------------------------------------------------------

## 8. Technology choices

``` text
Language             Kotlin
UI                   Jetpack Compose
Minimum Android      Android 10 / API 29
Build                Gradle Kotlin DSL
Telephony            CallScreeningService
Database             Room / SQLite
Settings             Jetpack DataStore
Number handling      libphonenumber
Concurrency          Kotlin Coroutines
CI/CD                GitHub Actions
Release hosting      GitHub Releases
Distribution         Signed APK
```

Avoid dependency injection frameworks unless complexity later
demonstrates a genuine need. Constructor injection and a small
application container are sufficient.

------------------------------------------------------------------------

## 9. Android call screening

The application uses Android's supported `CallScreeningService`.

It does not:

-   Replace the dialler
-   Intercept modem traffic
-   Require root
-   Use accessibility workarounds
-   Poll call state
-   Run continuously
-   Require a foreground-service notification

Android Telecom invokes the service when an incoming call requires
screening.

The main entry point is:

``` kotlin
override fun onScreenCall(callDetails: Call.Details)
```

The service evaluates the number and responds through:

``` kotlin
respondToCall(callDetails, response)
```

------------------------------------------------------------------------

## 10. Call-screening role

The application requests:

``` kotlin
RoleManager.ROLE_CALL_SCREENING
```

The user must approve the Android system role request.

Flow:

``` text
Install APK
    |
Open application
    |
Enable call filtering
    |
Android system role dialog
    |
User approves
    |
Application becomes call-screening provider
```

The application does not need to become the default dialler.

Every time the application UI starts, it should query `RoleManager` for
the actual role state rather than storing an `enabled` boolean.

------------------------------------------------------------------------

## 11. Manifest

The screening service is declared using the system binding permission:

``` xml
<service
    android:name=".screening.CallScreeningServiceImpl"
    android:permission="android.permission.BIND_SCREENING_SERVICE"
    android:exported="true">

    <intent-filter>
        <action android:name="android.telecom.CallScreeningService" />
    </intent-filter>

</service>
```

`BIND_SCREENING_SERVICE` is used by Android when binding Telecom to the
service. It is not a conventional runtime permission requested from the
user.

------------------------------------------------------------------------

## 12. Permission policy

Do not request permissions unless they become strictly necessary.

The application should initially avoid:

``` text
INTERNET
ACCESS_NETWORK_STATE
READ_CALL_LOG
WRITE_CALL_LOG
READ_PHONE_STATE
CALL_PHONE
ANSWER_PHONE_CALLS
READ_CONTACTS
```

In particular, omit:

``` xml
<uses-permission android:name="android.permission.INTERNET" />
```

The application therefore has no direct Internet capability.

The only special user interaction required for the core function is
granting the Android call-screening role.

------------------------------------------------------------------------

## 13. Contact behaviour

Do not request `READ_CONTACTS`.

This intentionally retains Android's normal call-screening behaviour for
calls associated with contacts and reduces the risk of broad prefix
rules affecting known callers.

If screening saved contacts ever becomes necessary, treat it as an
explicit future design change rather than silently adding contact
access.

------------------------------------------------------------------------

## 14. Background behaviour

There is no continuously running application service.

Normal operation is:

``` text
Application UI closed
Application process may not exist
        |
Incoming call
        |
Android Telecom
        |
Bind/start CallScreeningService
        |
Read local rules
        |
Make decision
        |
ALLOW or BLOCK
```

No `BOOT_COMPLETED` receiver should be necessary for normal screening.

Do not implement WorkManager, polling, alarms or a foreground service
for call screening.

------------------------------------------------------------------------

## 15. Rule model

Two blocking rule types exist:

``` kotlin
enum class RuleType {
    EXACT,
    PREFIX
}
```

Suggested entity:

``` kotlin
@Entity(tableName = "rules")
data class RuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: RuleType,
    val value: String,
    val enabled: Boolean = true,
    val createdAt: Long
)
```

Example data:

``` text
id   type     value          enabled
1    EXACT    +61412345678   true
2    PREFIX   +6128          true
3    PREFIX   +6139          true
```

------------------------------------------------------------------------

## 16. Matching behaviour

Exact rule:

``` text
Rule:     +61412345678
Incoming: +61412345678
Result:   BLOCK
```

Prefix rule:

``` text
Rule:     +6128
Incoming: +61281234567
Result:   BLOCK
```

The matching engine should have no Android dependencies.

Conceptually:

``` kotlin
fun shouldBlock(number: String, rules: List<Rule>): Boolean =
    rules.any { rule ->
        when (rule.type) {
            RuleType.EXACT -> number == rule.value
            RuleType.PREFIX -> number.startsWith(rule.value)
        }
    }
```

Any enabled matching rule results in a block.

There are no allow rules or precedence rules.

------------------------------------------------------------------------

## 17. Failure behaviour

Screening must fail open.

If the application:

-   Cannot parse a number
-   Cannot read its rules
-   Encounters corrupt local data
-   Encounters an unexpected exception

the call should be allowed.

Conceptually:

``` kotlin
try {
    if (shouldBlock(call)) {
        block(call)
    } else {
        allow(call)
    }
} catch (exception: Exception) {
    allow(call)
}
```

A software failure must never become an accidental blanket call block.

------------------------------------------------------------------------

## 18. Private and withheld calls

A call may not contain a usable number.

Examples include:

``` text
Private
Withheld
Unknown
Unavailable
Restricted
```

Provide an explicit setting:

``` text
Block private / withheld callers
OFF
```

Default it to `OFF`.

If enabled, calls without a usable caller number can be blocked
independently of exact and prefix rules.

------------------------------------------------------------------------

## 19. Call response

A blocked call should be disallowed and rejected using `CallResponse`.

The exact response behaviour should be verified on the target Android
device because dialler and manufacturer behaviour can differ.

Allowed calls receive an explicit allow response.

------------------------------------------------------------------------

## 20. Local blocked-call history

Maintain an application-owned history without reading Android's system
call log.

Store:

``` text
id
phone_number
matched_rule_id
timestamp
```

Example UI:

``` text
Blocked calls

Today

18:42  02 8123 4567
       Matched 02 8*

15:10  0412 345 678
       Exact number
```

This is useful for confirming that rules are behaving as intended.

Use bounded retention, for example:

``` text
Maximum history records: 500
```

Cleanup can happen as part of inserts. No scheduled background job is
required.

------------------------------------------------------------------------

## 21. Storage

Room tables:

``` text
rules
-------------------------
id
type
value
enabled
created_at

blocked_calls
-------------------------
id
phone_number
rule_id
timestamp
```

DataStore settings:

``` text
blockPrivateNumbers
historyEnabled
```

The Australian region does not need to be configurable unless there is a
future requirement. The application can treat `AU` as its default
parsing region while still accepting explicit international `+` numbers.

------------------------------------------------------------------------

## 22. Rule cache and performance

The call decision path must remain short:

``` text
Incoming call
    |
Load/read local rules
    |
Normalise number
    |
Exact lookup
    |
Prefix lookup
    |
Respond
```

Never perform network operations in this path.

An in-memory representation can contain:

``` kotlin
val exactNumbers: Set<String>
val prefixes: List<String>
```

Exact lookup uses:

``` kotlin
exactNumbers.contains(number)
```

Prefix lookup uses:

``` kotlin
prefixes.any(number::startsWith)
```

For a personal rule set, linear prefix matching is appropriate. Do not
introduce tries, Bloom filters or other specialised structures without
evidence they are required.

------------------------------------------------------------------------

## 23. User interface

Use one Compose activity with simple navigation.

Primary screens:

1.  Rules
2.  Add/Edit Rule
3.  Blocked History
4.  Settings

### Rules screen

``` text
Call Filter

Call screening
Enabled

Blocked numbers

02 8*
Prefix                           [toggle]

0412 345 678
Exact                            [toggle]

03 9*
Prefix                           [toggle]

                         + Add rule
```

Allow delete and edit operations.

------------------------------------------------------------------------

## 24. Add/Edit Rule screen

``` text
Add blocking rule

Type

( ) Exact number
(*) Prefix / range

Number or prefix

[ 02 8*                  ]

Blocks numbers beginning with:
02 8

                 Cancel    Add
```

Accepted examples:

``` text
02 8
02 8*
(02) 8
+61 2 8
0412 345 678
+61 412 345 678
```

The application normalises the input before storage.

For an exact rule, require a complete valid number.

For a prefix rule, allow a valid partial Australian prefix.

------------------------------------------------------------------------

## 25. Broad-rule warnings

The owner must remain free to create broad rules, but dangerous rules
should be obvious.

Example:

``` text
This is a broad rule

+61*

It may block most Australian calls.

Cancel    Add anyway
```

Warn rather than prohibit.

Warnings should apply to unusually short prefixes such as:

``` text
+61
+612
+613
+614
```

The threshold should be a small, explicit rule in the validation layer.

------------------------------------------------------------------------

## 26. Duplicate rules

Reject exact duplicates:

``` text
PREFIX +6128
PREFIX +6128
```

Do not attempt sophisticated redundancy detection.

For example, allow:

``` text
PREFIX +6128
EXACT  +61281234567
```

even though the exact rule is already covered by the prefix.

Predictability is preferable to clever rule rewriting.

------------------------------------------------------------------------

## 27. Settings screen

Keep settings small:

``` text
Settings

Call screening
Enabled

Australian number format
+61 / AU

Block private / withheld callers
OFF

Keep blocked-call history
ON

About
Version 1.x.x
```

If the screening role is not held, the screen should provide an action
to request it.

------------------------------------------------------------------------

## 28. Onboarding

First launch:

``` text
Call Filter

Block unwanted calls using exact Australian
phone numbers or number prefixes.

Everything stays on this phone.
No Internet connection is used.

Enable call filtering
```

After Android grants the role:

``` text
Call filtering enabled

Add first rule
```

No tutorial, account, cloud setup or multi-step wizard is required.

------------------------------------------------------------------------

## 29. Project structure

``` text
app/
+-- src/main/java/.../
    +-- MainActivity.kt
    +-- CallFilterApplication.kt
    |
    +-- data/
    |   +-- AppDatabase.kt
    |   +-- RuleDao.kt
    |   +-- BlockedCallDao.kt
    |   +-- RuleEntity.kt
    |   +-- BlockedCallEntity.kt
    |   +-- RuleRepository.kt
    |
    +-- domain/
    |   +-- Rule.kt
    |   +-- RuleType.kt
    |   +-- RuleMatcher.kt
    |   +-- NumberNormaliser.kt
    |   +-- RuleValidator.kt
    |
    +-- screening/
    |   +-- CallScreeningServiceImpl.kt
    |
    +-- settings/
    |   +-- SettingsRepository.kt
    |
    +-- ui/
        +-- RulesScreen.kt
        +-- RuleEditorScreen.kt
        +-- HistoryScreen.kt
        +-- SettingsScreen.kt
        +-- components/
```

------------------------------------------------------------------------

## 30. Security and privacy

Security properties:

-   No Internet permission
-   No root
-   No backend
-   No authentication secrets
-   No WebView
-   No dynamic code
-   No advertising SDK
-   No analytics SDK
-   No remote configuration
-   Private application database
-   Screening service protected by `BIND_SCREENING_SERVICE`
-   Minimal exported Android components
-   Release APK signed
-   Signing key never committed to Git

Release builds should avoid logging full caller numbers to Logcat.

The local history is the intended place for diagnostic call information.

------------------------------------------------------------------------

## 31. Backup

For personal use, Android backup can be enabled so filtering rules can
survive device migration.

If stronger local-only semantics are preferred, disable Android backup
with:

``` xml
android:allowBackup="false"
```

This is a deployment preference rather than a requirement of the
screening architecture.

------------------------------------------------------------------------

## 32. Testing

### Unit tests

Cover at minimum:

-   Australian mobile normalisation
-   NSW/ACT `02` normalisation
-   Victoria/Tasmania `03` normalisation
-   Queensland `07` normalisation
-   SA/WA/NT `08` normalisation
-   Explicit `+61` input
-   International E.164 input
-   Exact matches
-   Prefix matches
-   Non-matches
-   Spaces and punctuation
-   Prefix wildcard removal
-   Invalid numbers
-   Invalid prefixes
-   Duplicate rules
-   Broad-prefix warnings
-   Private-number behaviour
-   Failure-open behaviour

Examples:

``` text
0412 345 678 -> +61412345678
02 8123 4567 -> +61281234567
03 9123 4567 -> +61391234567

PREFIX +6128:
+61281234567 -> BLOCK
+61291234567 -> ALLOW

EXACT +61412345678:
+61412345678 -> BLOCK
+61412345679 -> ALLOW
```

### Instrumented/device tests

Test on the intended physical Android device:

-   App in foreground
-   App in background
-   App process killed normally
-   Screen locked
-   Device rebooted
-   Battery saver enabled
-   Do Not Disturb enabled
-   Exact blocked number
-   Prefix blocked number
-   Non-matching number
-   Private/withheld caller
-   Saved contact
-   Unsaved caller
-   Australian mobile caller
-   Australian landline caller
-   International caller
-   Screening role removed
-   Application upgraded over an existing installation

Also explicitly test Android's `Force stop` behaviour separately from
normal process termination.

------------------------------------------------------------------------

## 33. Build variants

Use conventional Android variants:

``` text
debug
release
```

Debug:

-   Development signing
-   Verbose diagnostic logging where useful
-   Not distributed

Release:

-   Private release signing key
-   Minification/resource shrinking if testing confirms compatibility
-   Minimal logging
-   Versioned APK
-   Produced by CI for tagged releases

------------------------------------------------------------------------

## 34. Versioning

Use semantic-style application versions:

``` text
v1.0.0
v1.0.1
v1.1.0
```

Git tags are the release source of truth.

Example:

``` bash
git tag v1.0.0
git push origin v1.0.0
```

The Android `versionName` should correspond to the release version.

`versionCode` must monotonically increase. It can be derived from an
explicit project value or a controlled release mechanism rather than
relying on a non-deterministic timestamp.

------------------------------------------------------------------------

## 35. GitHub Actions CI pipeline

CI should run for pull requests and pushes to the main branch.

Pipeline:

``` text
Checkout
   |
Set up JDK
   |
Set up Gradle
   |
Run unit tests
   |
Run Android lint
   |
Build debug APK
```

Suggested workflow file:

``` text
.github/workflows/ci.yml
```

Example:

``` yaml
name: CI

on:
  pull_request:
  push:
    branches:
      - main

permissions:
  contents: read

jobs:
  test:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "21"

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Validate Gradle wrapper
        uses: gradle/actions/wrapper-validation@v4

      - name: Unit tests
        run: ./gradlew test

      - name: Android lint
        run: ./gradlew lint

      - name: Build debug APK
        run: ./gradlew assembleDebug
```

Pin action revisions more strictly later if supply-chain hardening is
desired.

------------------------------------------------------------------------

## 36. Automated GitHub release pipeline

A pushed version tag automatically creates the signed APK and publishes
it to GitHub Releases.

Trigger:

``` text
v*
```

Example:

``` text
v1.0.0
```

Release flow:

``` text
Push v1.0.0 tag
       |
GitHub Actions
       |
Tests + lint
       |
Build signed release APK
       |
Verify APK exists
       |
Create GitHub Release
       |
Attach APK
```

Suggested workflow:

``` text
.github/workflows/release.yml
```

Example:

``` yaml
name: Release

on:
  push:
    tags:
      - "v*"

permissions:
  contents: write

jobs:
  release:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "21"

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Validate Gradle wrapper
        uses: gradle/actions/wrapper-validation@v4

      - name: Decode signing keystore
        env:
          KEYSTORE_BASE64: ${{ secrets.ANDROID_KEYSTORE_BASE64 }}
        run: |
          printf '%s' "$KEYSTORE_BASE64" | base64 --decode > release.keystore

      - name: Test and lint
        run: |
          ./gradlew test
          ./gradlew lint

      - name: Build signed release
        env:
          ANDROID_KEYSTORE_PATH: ${{ github.workspace }}/release.keystore
          ANDROID_KEYSTORE_PASSWORD: ${{ secrets.ANDROID_KEYSTORE_PASSWORD }}
          ANDROID_KEY_ALIAS: ${{ secrets.ANDROID_KEY_ALIAS }}
          ANDROID_KEY_PASSWORD: ${{ secrets.ANDROID_KEY_PASSWORD }}
        run: ./gradlew assembleRelease

      - name: Prepare release artifact
        run: |
          VERSION="${GITHUB_REF_NAME#v}"
          cp app/build/outputs/apk/release/app-release.apk \
             "call-filter-${VERSION}.apk"

      - name: Publish GitHub release
        env:
          GH_TOKEN: ${{ github.token }}
        run: |
          gh release create "${GITHUB_REF_NAME}" \
            "call-filter-${GITHUB_REF_NAME#v}.apk" \
            --generate-notes \
            --title "${GITHUB_REF_NAME}"
```

The repository's workflow permissions must permit GitHub Actions to
create releases.

------------------------------------------------------------------------

## 37. Release signing

Generate one private Android release keystore and retain it permanently.

The same signing identity must be used for upgrades.

Never commit:

``` text
*.keystore
*.jks
keystore.properties
signing passwords
```

Store CI signing material as GitHub Actions secrets:

``` text
ANDROID_KEYSTORE_BASE64
ANDROID_KEYSTORE_PASSWORD
ANDROID_KEY_ALIAS
ANDROID_KEY_PASSWORD
```

The keystore can be converted to a single-line Base64 value before
adding it as a repository secret.

The Gradle release signing configuration should read credentials from
environment variables in CI.

The local development environment may use an uncommitted
`keystore.properties` file or equivalent environment variables.

------------------------------------------------------------------------

## 38. Release integrity

After building, the release workflow should eventually include APK
verification before publication.

Useful checks include:

-   APK exists and is non-empty
-   Package name is correct
-   `versionName` matches the Git tag
-   APK is signed
-   Release tests and lint have passed

A later hardening step can also publish a SHA-256 checksum:

``` text
call-filter-1.0.0.apk
call-filter-1.0.0.apk.sha256
```

This is useful for manually installed APKs.

------------------------------------------------------------------------

## 39. Release process

Normal development:

``` text
feature branch
    |
pull request
    |
CI
    |
merge to main
```

Release:

``` bash
git checkout main
git pull
git tag v1.0.0
git push origin v1.0.0
```

Everything after the tag push is automated.

The resulting GitHub Release contains:

``` text
Call Filter v1.0.0

Assets:
call-filter-1.0.0.apk
```

The APK can then be installed directly on the personal Android device.

------------------------------------------------------------------------

## 40. Installation and upgrades

Initial installation can use:

``` bash
adb install call-filter-1.0.0.apk
```

An upgrade can use:

``` bash
adb install -r call-filter-1.1.0.apk
```

Alternatively, the released APK can be opened directly on the Android
device after allowing installation from the selected source.

Because every release is signed with the same private key and uses the
same package ID, Android treats later releases as upgrades and preserves
the application's database and settings.

------------------------------------------------------------------------

## 41. Explicit non-goals

Do not build:

-   Backend services
-   Firebase
-   User accounts
-   Cloud synchronisation
-   Caller-ID database
-   Spam reputation APIs
-   Community reporting
-   AI classification
-   Advertising
-   Analytics
-   Remote configuration
-   SMS filtering
-   Default dialler functionality
-   Contact management
-   Regex rules
-   Scheduled blocking
-   Geographic reputation rules
-   Automatic Australian spam lists
-   Play Store publishing pipeline

The application remains a personal, deterministic call firewall
controlled entirely by its owner.

------------------------------------------------------------------------

## 42. Final design

``` text
                 +----------------------+
                 | Android Telecom      |
                 +----------+-----------+
                            |
                     Incoming call
                            |
                            v
              +---------------------------+
              | CallScreeningService      |
              +-------------+-------------+
                            |
                            v
              +---------------------------+
              | Australian Number         |
              | Normaliser                |
              | AU / +61                  |
              +-------------+-------------+
                            |
                            v
              +---------------------------+
              | RuleMatcher               |
              |                           |
              | Exact:  +61412345678      |
              | Prefix: +6128             |
              +-------------+-------------+
                            |
                      +-----+-----+
                      |           |
                    BLOCK       ALLOW


        +-------------------------------------+
        | Jetpack Compose                    |
        | Rules | History | Settings         |
        +------------------+------------------+
                           |
                           v
        +-------------------------------------+
        | Room / SQLite + DataStore           |
        +-------------------------------------+
```

Development and release:

``` text
Developer
    |
GitHub
    |
Pull Request
    |
GitHub Actions CI
    |
Tests + Lint + Build
    |
Merge
    |
Tag v1.x.x
    |
GitHub Actions Release
    |
Signed APK
    |
GitHub Release
    |
Personal Android device
```

The completed application is intentionally narrow: a fast Australian
Android call filter that blocks exact numbers and user-defined prefixes,
works through Android's supported call-screening mechanism, stores
everything locally, has no Internet dependency, requires no root access,
consumes effectively no resources while idle, and is automatically built
and released as a signed APK through GitHub Actions.
