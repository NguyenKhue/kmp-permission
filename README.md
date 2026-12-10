# kmp-permission — runtime permissions for Kotlin Multiplatform (Android + iOS)

Android has a real controller; iOS is a placeholder (the permission modules compile and link, but
have no iOS implementation yet).

| Module | What it is |
|---|---|
| `dev.lowtide.permission:permission-core` | `Permission`, `PermissionStatus`, `PermissionController`: reading and requesting permissions. No Compose. |
| `dev.lowtide.permission:permission-ui-compose` | The Compose side: providing the controller to screens, and (to come) permission state and rationale / go-to-Settings UI. |
| `dev.lowtide.permission:permission-camera` | `CameraPermission` (`CAMERA`). |
| `dev.lowtide.permission:permission-microphone` | `MicrophonePermission` (`RECORD_AUDIO`). |
| `dev.lowtide.permission:permission-notifications` | `NotificationsPermission` (`POST_NOTIFICATIONS` on API 33+, `areNotificationsEnabled()` on every API). |
| `dev.lowtide.permission:permission-location` | `LocationPermission`, foreground only (`ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION`). |

Each permission is its own module, so an app depends on exactly the permissions it uses and, on iOS,
links only their frameworks.

Published to GitHub Packages (`lowtide-club/kmp-permission`) by pushing a tag
`v<version>` matching `version` in `build.gradle.kts`.

## Use it

```kotlin
dependencies {
    implementation("dev.lowtide.permission:permission-core:<version>")
    implementation("dev.lowtide.permission:permission-ui-compose:<version>")
    // One per permission the app asks for:
    implementation("dev.lowtide.permission:permission-camera:<version>")
    implementation("dev.lowtide.permission:permission-microphone:<version>")
    implementation("dev.lowtide.permission:permission-notifications:<version>")
    implementation("dev.lowtide.permission:permission-location:<version>")
}
```

The library never declares permissions for you: the app puts its own `<uses-permission>` entries in
`AndroidManifest.xml`. A missing entry makes `PermissionController.request` throw an
`IllegalStateException` naming the permission.

On Android, install the controller once, from the host's `Application` (not from an Activity, so it
sees the first Activity too):

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        PermissionsAndroid.install(this)
    }
}
```

Code that does not keep the returned controller (an Activity, for example) reads
`PermissionsAndroid.controller`.

## Build

```bash
./gradlew build
```

Android host tests only: `./gradlew testAndroidHostTest`. iOS: `./gradlew iosSimulatorArm64Test`.

## Sample app

`sample/` is an example app that uses the modules as project dependencies; it is never published.
It lists the four permissions with their statuses. On Android it runs on the real controller
installed by `SampleApplication`; on iOS it runs on `FakePermissionController` provided through
`LocalPermissionController`, because there is no iOS controller yet.

| Path | What it is |
|---|---|
| `sample/shared` | The Compose screen (commonMain) and the iOS entry point `MainViewController()`. |
| `sample/androidApp` | Android host: `./gradlew :sample:androidApp:installDebug`. |
| `sample/iosApp` | Xcode project hosting it on iOS; its build phase runs `:sample:shared:embedAndSignAppleFrameworkForXcode`. |
