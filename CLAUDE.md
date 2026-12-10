# CLAUDE.md

kmp-permission: a Kotlin Multiplatform library (Android + iOS) for runtime
permissions, split like lowtide-club/kmp-ads — a Compose-free core and a Compose
module on top. Currently a skeleton: API shapes only, no platform code.

## Commands

```bash
./gradlew build                                   # everything, both platforms' tests
./gradlew :permission-core:testAndroidHostTest    # one module, Android host
./gradlew iosSimulatorArm64Test                   # iOS side
```

## Rules

- `explicitApi()` is on: everything public is a published API decision.
- `permission-core` never depends on Compose. Its value types are listed in
  `permission-ui-compose/compose-stability.conf` instead of carrying `@Immutable`.
- Compose UI tests live in `commonTest` as `abstract …TestCases`, with a concrete
  subclass in `iosTest` and a Robolectric (`@Config(sdk = [35])`) one in
  `androidHostTest` — the same convention as kmp-app-template.
- Versions follow kmp-app-template's catalog (Kotlin, CMP, AGP, compileSdk) so a
  consumer compiles everything against one SDK.
- Bump `version` in the root `build.gradle.kts`, then tag `v<version>` to publish.
