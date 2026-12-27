# CLAUDE.md

kmp-permission: a Kotlin Multiplatform library (Android + iOS) for runtime
permissions, split like lowtide-club/kmp-ads — a Compose-free core and a Compose
module on top (`PermissionFlow`: when to explain what; the popup itself is always the app's).

## Commands

```bash
./gradlew build                                   # everything, both platforms' tests
./gradlew :permission-core:testAndroidHostTest    # one module, Android host
./gradlew :sample:shared:testAndroidHostTest      # every permission on every Android version from 24
./gradlew lint                                    # no call that a phone of minSdk does not have
./gradlew iosSimulatorArm64Test                   # iOS side
```

## Rules

- `explicitApi()` is on: everything public is a published API decision.
- `permission-core` never depends on the Compose runtime or compiler. Its value types carry
  `@Immutable`/`@Stable` from `androidx.compose.runtime:runtime-annotation` (annotations only,
  stdlib-only), so every consumer's Compose compiler sees them as stable without a
  stability-config file.
- Compose UI tests live in `commonTest` as `abstract …TestCases`, with a concrete
  subclass in `iosTest` and a Robolectric (`@Config(sdk = [35])`) one in
  `androidHostTest` — the same convention as kmp-app-template.
- Versions follow kmp-app-template's catalog (Kotlin, CMP, AGP, compileSdk) so a
  consumer compiles everything against one SDK.
- What a consumer must compile against is `android-minCompileSdk`, written into every AAR by the
  root `build.gradle.kts`. It follows the dependencies (activity, core), not our own compileSdk;
  raise it only when one of them does.
- An iOS handler overrides `statusNow()` when its framework has a property to read, and `status()`
  only when it has to wait for a callback. Never both, and never block to turn one into the other.
- A permission with a Settings page of its own says so in its handler (`settingsIntent` on Android,
  `settingsUrl` on iOS); the controller falls back to the app's page.
- Bump `version` in the root `build.gradle.kts`, then tag `v<version>` to publish.
