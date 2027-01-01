# CLAUDE.md

kmp-permission: a Kotlin Multiplatform library (Android + iOS) for runtime
permissions, split like lowtide-club/kmp-ads — a Compose-free core, which also decides when an app
has to explain what (`PermissionFlow`; the popup itself is always the app's), and a thin Compose
module on top (`rememberPermissionFlow`).

## Commands

```bash
./gradlew build                                   # everything, both platforms' tests
./gradlew :permission-core:testAndroidHostTest    # one module, Android host
./gradlew :sample:shared:testAndroidHostTest      # every permission on every Android version from 24
./gradlew lint                                    # no call that a phone of minSdk does not have
./gradlew iosSimulatorArm64Test                   # iOS side
./gradlew checkKotlinAbi                          # the public API is the one recorded in */api
./gradlew updateKotlinAbi                         # record an API change that is meant
```

## Rules

- `explicitApi()` is on: everything public is a published API decision. It is recorded in each
  module's `api` folder; commit the new record together with the change, and read its diff.
- After the first release, only add. A new member of `PermissionController` or of a handler interface
  gets a default, because apps implement the one in their tests and modules may be older than the
  core. A new constructor or function parameter gets an overload with the old signature. No public
  `data class` where a field may be added later (`PermissionResult` is a plain class for that).
- A `PermissionFlow` run ends in exactly one `onResult`, whatever the user does. A new way out needs a
  `PermissionResult.End` and a test.
- With `explainFirst` no system prompt comes without the app's popup before it: stores demand that, so an
  uncertain `PermanentlyDenied` leads to Settings instead of trying the prompt. Back from there it is tried:
  the popup that led to Settings was the one before it.
- `permission-core` never depends on the Compose runtime or compiler. Its value types carry
  `@Immutable`/`@Stable` from `androidx.compose.runtime:runtime-annotation` (annotations only,
  stdlib-only), so every consumer's Compose compiler sees them as stable without a
  stability-config file.
- Compose UI tests live in `commonTest` as `abstract …TestCases`, with a concrete
  subclass in `iosTest` and a Robolectric (`@Config(sdk = [35])`) one in
  `androidHostTest` — the same convention as kmp-app-template.
- Versions follow kmp-app-template's catalog (CMP, AGP, compileSdk) so a consumer compiles everything
  against one SDK. Kotlin does not: it stays at the oldest minor version that Compose allows (2.4),
  because an iOS app cannot use a library that a newer minor version of Kotlin has compiled.
  `languageVersion` does not change that; the klib keeps the ABI version of its compiler. An Apple
  API that Kotlin has no binding for yet goes through a Swift bridge (`permission-sensorkit`).
- A new module is in `permission-bom` by itself, by its name `permission-…`.
- What a consumer must compile against is `android-minCompileSdk`, written into every AAR by the
  root `build.gradle.kts`. It follows the dependencies (activity, core), not our own compileSdk;
  raise it only when one of them does.
- An iOS handler overrides `statusNow()` when its framework has a property to read, and `status()`
  only when it has to wait for a callback. Never both, and never block to turn one into the other.
- A permission with a Settings page of its own says so in its handler (`settingsIntent` on Android,
  `settingsUrl` on iOS); the controller falls back to the app's page.
- Bump `version` in the root `build.gradle.kts`, then tag `v<version>` to publish.
