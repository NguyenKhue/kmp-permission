# kmp-permission — runtime permissions for Kotlin Multiplatform (Android + iOS)

Android and iOS both have a real controller: the same `PermissionController` API and the same seven
`PermissionStatus` values, so app code writes no platform branches. What differs is only how a
controller comes into existence, because Android needs an Activity to launch its dialog from and iOS
asks each framework directly.

## Modules

Each permission is its own module, so an app depends on exactly the permissions it uses and, on iOS,
links only their frameworks. The library never declares a permission for you. The Android names
below are short for `android.permission.*`.

| Module | Objects | Android: `<uses-permission>` | iOS: `Info.plist` key | When a platform has no such permission |
|---|---|---|---|---|
| `permission-camera` | `CameraPermission` | `CAMERA` | `NSCameraUsageDescription` | — |
| `permission-microphone` | `MicrophonePermission` | `RECORD_AUDIO` | `NSMicrophoneUsageDescription` | — |
| `permission-notifications` | `NotificationsPermission` | `POST_NOTIFICATIONS` (API 33+; below it the status comes from `areNotificationsEnabled()`, no declaration) | none | — |
| `permission-location` | `LocationPermission` | `ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION`, both | `NSLocationWhenInUseUsageDescription` | — |
| `permission-location` | `LocationAlwaysPermission` | the foreground pair above + `ACCESS_BACKGROUND_LOCATION` (API 29+) | both location keys, including `NSLocationAlwaysAndWhenInUseUsageDescription` | — |
| `permission-photos` | `PhotosPermission` | `READ_MEDIA_IMAGES` (required; `READ_MEDIA_VIDEO` optional — one of the pair is enough), `READ_MEDIA_VISUAL_USER_SELECTED` (API 34+, optional, for the selected-photos state), `READ_EXTERNAL_STORAGE` with `maxSdkVersion="32"` (API 32 and below) | `NSPhotoLibraryUsageDescription` | — |
| `permission-contacts` | `ContactsPermission` | `READ_CONTACTS` (required), `WRITE_CONTACTS` (optional) | `NSContactsUsageDescription` | — |
| `permission-calendar` | `CalendarPermission` | `READ_CALENDAR` / `WRITE_CALENDAR`: at least one required, the other optional (write-only reads `Limited`) | `NSCalendarsFullAccessUsageDescription` | — |
| `permission-reminders` | `RemindersPermission` | none | `NSRemindersFullAccessUsageDescription` | Android: `Unavailable` |
| `permission-bluetooth` | `BluetoothPermission` | API 31+: `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`, at least one required, the other optional; below 31: `ACCESS_FINE_LOCATION` (add `maxSdkVersion="30"` when nothing else needs location) | `NSBluetoothAlwaysUsageDescription` | — |
| `permission-motion` | `MotionPermission` | `ACTIVITY_RECOGNITION` (API 29+; below 29 reads `Granted` without a declaration) | `NSMotionUsageDescription` | — |
| `permission-media-library` | `MediaLibraryPermission` | `READ_MEDIA_AUDIO` (API 33+), `READ_EXTERNAL_STORAGE` with `maxSdkVersion="32"` below | `NSAppleMusicUsageDescription` | — |
| `permission-speech` | `SpeechPermission` | none | `NSSpeechRecognitionUsageDescription` | Android: `Granted` |
| `permission-tracking` | `TrackingPermission` | none (the advertising ID's own `com.google.android.gms.permission.AD_ID` is separate) | `NSUserTrackingUsageDescription` | Android: `Granted` |
| `permission-phone` | `PhoneStatePermission` | `READ_PHONE_STATE` | none | iOS: `Unavailable` |
| `permission-phone` | `PhoneNumbersPermission` | `READ_PHONE_NUMBERS` (API 26+) | none | iOS: `Unavailable` |
| `permission-phone` | `CallPhonePermission` | `CALL_PHONE` | none | iOS: `Unavailable` |
| `permission-phone` | `AnswerPhoneCallsPermission` | `ANSWER_PHONE_CALLS` (API 26+) | none | iOS: `Unavailable` |
| `permission-sms` | `SendSmsPermission` | `SEND_SMS` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-sms` | `ReadSmsPermission` | `READ_SMS` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-sms` | `ReceiveSmsPermission` | `RECEIVE_SMS` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-call-log` | `CallLogPermission` | `READ_CALL_LOG` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-body-sensors` | `BodySensorsPermission` | `BODY_SENSORS`, or `android.permission.health.READ_HEART_RATE` once the app targets API 36 and runs there | none | iOS: `Unavailable` |
| `permission-nearby-wifi` | `NearbyWifiPermission` | `NEARBY_WIFI_DEVICES` (API 33+); `ACCESS_FINE_LOCATION` below (with `maxSdkVersion="32"` when location is not otherwise used) | none | iOS: `Unavailable` |

Two modules sit under the permissions:

| Module | What it is |
|---|---|
| `dev.lowtide.permission:permission-core` | `Permission`, `PermissionStatus`, `PermissionController`: reading and requesting permissions. No Compose. |
| `dev.lowtide.permission:permission-ui-compose` | The Compose side: providing the controller to screens, and (to come) permission state and rationale / go-to-Settings UI. |

**Declare only the half the app uses.** An object asks for every permission of its pair that the
manifest declares, and a missing optional declaration simply means that half is never asked and
never blocks a grant. So an image-only app that declares `READ_MEDIA_IMAGES` alone reads `Granted`
without `READ_MEDIA_VIDEO`; a connect-only Bluetooth app declares only `BLUETOOTH_CONNECT`; contacts
needs only `READ_CONTACTS`; calendar needs only one of its pair. At the same time an old-API
permission stays capped with `android:maxSdkVersion` (`READ_EXTERNAL_STORAGE` at 32,
`ACCESS_FINE_LOCATION` at 30 when it exists only for Bluetooth), so a newer device never carries a
declaration it cannot use. A missing *required* declaration makes `PermissionController.request`
throw an `IllegalStateException` naming the permission; nothing is prompted.

**Location always takes two requests.** The first `request(LocationAlwaysPermission)` asks for
foreground location and reads `Limited(ForegroundLocationOnly)`; only a later call asks for
background access. On Android from API 29 that second step is a Settings page rather than a dialog,
and a refused upgrade reads the same `Limited` state so the UI can offer it again. On iOS the second
step is the system's once-per-launch Always upgrade prompt.

**Heart rate goes through Health Connect.** On API 36+, once the app targets 36, `BodySensorsPermission`
asks for `android.permission.health.READ_HEART_RATE`. Health Connect then shows its dialog only if the
app exports an activity (or `<activity-alias>`) with the action `android.intent.action.VIEW_PERMISSION_USAGE`,
the category `android.intent.category.HEALTH_PERMISSIONS` and
`android:permission="android.permission.START_VIEW_PERMISSION_USAGE"`; without it the request
returns at once with no dialog. The sample's `AndroidManifest.xml` has one.

**SMS and call log are Play-restricted.** Google Play installs `SEND_SMS`, `READ_SMS`,
`RECEIVE_SMS` and `READ_CALL_LOG` only for an app that is the device's default SMS handler or
dialer, and a build that is not allowlisted is refused with no dialog. The system's refusal cannot
be told apart from a dismissed prompt, so the status stays `NotDetermined` and every request returns
at once without a dialog. Telephony permissions also imply telephony hardware to Play,
so declare `<uses-feature android:name="android.hardware.telephony" android:required="false" />`
where the app should install without a radio; the phone and SMS objects then read `Unavailable`.

Published to GitHub Packages (`lowtide-club/kmp-permission`) by pushing a tag
`v<version>` matching `version` in `build.gradle.kts`.

## Use it

```kotlin
dependencies {
    implementation("dev.lowtide.permission:permission-core:<version>")
    implementation("dev.lowtide.permission:permission-ui-compose:<version>")
    // One per permission the app asks for, each its own module:
    implementation("dev.lowtide.permission:permission-camera:<version>")
    implementation("dev.lowtide.permission:permission-notifications:<version>")
    implementation("dev.lowtide.permission:permission-photos:<version>")
    implementation("dev.lowtide.permission:permission-location:<version>")
}
```

The app puts its own `<uses-permission>` entries in `AndroidManifest.xml` (see the table above). A
missing required entry makes `PermissionController.request` throw an `IllegalStateException` naming
the permission.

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

On iOS there is nothing to install: `PermissionsIos.controller` is one lazily created controller for
the process, so every screen queues its prompts on the same one (iOS shows at most one system alert
at a time).

```kotlin
// In the Compose entry point, or wherever the app provides the controller.
SampleApp(PermissionsIos.controller)
```

The app declares the purpose string of each permission it asks for in its `Info.plist`; the key is in
the table above. `NotificationsPermission` has none, and permissions iOS does not have take none
either. `SpeechPermission` does not include the microphone: an app that listens asks for
`MicrophonePermission` too, exactly as on Android.

A missing key makes `PermissionController.request` throw an `IllegalStateException` naming it,
before any framework is touched: iOS terminates the app when a framework prompts without one. No
privacy manifest is needed — the library stores no flags (iOS itself has `notDetermined`) and uses
no "required reason" API.

## Build

```bash
./gradlew build
```

Android host tests only: `./gradlew testAndroidHostTest`. iOS: `./gradlew iosSimulatorArm64Test`.

## Sample app

`sample/` is an example app that uses the modules as project dependencies; it is never published.
It lists every permission object with its status and its Request / Settings buttons. On Android it
runs on the real controller installed by `SampleApplication` and declares every permission from the
table; on iOS it runs on `PermissionsIos.controller` through `LocalPermissionController`, with every
purpose string in `sample/iosApp/iosApp/Info.plist`.

| Path | What it is |
|---|---|
| `sample/shared` | The Compose screen (commonMain) and the iOS entry point `MainViewController()`. |
| `sample/androidApp` | Android host: `./gradlew :sample:androidApp:installDebug`. |
| `sample/iosApp` | Xcode project hosting it on iOS; its build phase runs `:sample:shared:embedAndSignAppleFrameworkForXcode`. |
