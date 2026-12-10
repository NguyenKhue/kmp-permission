# kmp-permission — runtime permissions for Kotlin Multiplatform (Android + iOS)

> **Skeleton.** The module layout, build, CI and publishing are in place; the
> permission logic and the Compose UI are not written yet.

| Module | What it is |
|---|---|
| `dev.lowtide.permission:permission-core` | `Permission`, `PermissionStatus`, `PermissionController`: reading and requesting permissions. No Compose. |
| `dev.lowtide.permission:permission-ui-compose` | The Compose side: providing the controller to screens, and (to come) permission state and rationale / go-to-Settings UI. |

Published to GitHub Packages (`lowtide-club/kmp-permission`) by pushing a tag
`v<version>` matching `version` in `build.gradle.kts`.

## Build

```bash
./gradlew build
```

Android host tests only: `./gradlew testAndroidHostTest`. iOS: `./gradlew iosSimulatorArm64Test`.

## Sample app

`sample/` is an example app that uses both modules as project dependencies; it is never published.
Until the library has platform code it runs on a fake controller (`FakePermissionController`)
provided through `LocalPermissionController`, and lists every `Permission` with its status.

| Path | What it is |
|---|---|
| `sample/shared` | The Compose screen (commonMain) and the iOS entry point `MainViewController()`. |
| `sample/androidApp` | Android host: `./gradlew :sample:androidApp:installDebug`. |
| `sample/iosApp` | Xcode project hosting it on iOS; its build phase runs `:sample:shared:embedAndSignAppleFrameworkForXcode`. |

