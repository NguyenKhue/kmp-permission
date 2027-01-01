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
| `permission-location` | `PreciseLocationPermission` | `ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION`, both (the same pair as `LocationPermission`) | `NSLocationWhenInUseUsageDescription` + `NSLocationTemporaryUsageDescriptionDictionary` entry named by `purposeKey` | — |
| `permission-bluetooth` | `BluetoothAdvertisePermission` | `BLUETOOTH_ADVERTISE` (API 31+); below 31 no declaration | `NSBluetoothAlwaysUsageDescription` | below API 31: `Granted` |
| `permission-photos` | `PhotosAddOnlyPermission` | none on API 29+; `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion="28"` below | `NSPhotoLibraryAddUsageDescription` | — |
| `permission-photos` | `MediaLocationPermission` | `ACCESS_MEDIA_LOCATION` (API 29+); below 29 no declaration | `NSPhotoLibraryUsageDescription` | below API 29: `Granted` once photos are |
| `permission-contacts` | `GetAccountsPermission` | `GET_ACCOUNTS` | none | iOS: `Unavailable` |
| `permission-phone` | `UseSipPermission` | `USE_SIP` | none | iOS: `Unavailable` |
| `permission-phone` | `AcceptHandoverPermission` | `ACCEPT_HANDOVER` (API 28+) | none | below API 28 and iOS: `Unavailable` |
| `permission-phone` | `AddVoicemailPermission` | `com.android.voicemail.permission.ADD_VOICEMAIL` | none | iOS: `Unavailable` |
| `permission-phone` | `ProcessOutgoingCallsPermission` | `PROCESS_OUTGOING_CALLS` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-sms` | `ReceiveMmsPermission` | `RECEIVE_MMS` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-sms` | `ReceiveWapPushPermission` | `RECEIVE_WAP_PUSH` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-sms` | `ReadCellBroadcastsPermission` | `READ_CELL_BROADCASTS` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-call-log` | `WriteCallLogPermission` | `WRITE_CALL_LOG` (Play-restricted) | none | iOS: `Unavailable` |
| `permission-body-sensors` | `BodySensorsBackgroundPermission` | `BODY_SENSORS_BACKGROUND` (API 33–35, or targeting below 36), or `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` (API 36+, targeting 36+) | none | iOS: `Unavailable` |
| `permission-health` | `HealthPermission` | `android.permission.health.READ_…` / `WRITE_…` for each requested type (e.g. `READ_STEPS`, `WRITE_STEPS`, `READ_HEART_RATE`) | `NSHealthShareUsageDescription` (read), `NSHealthUpdateUsageDescription` (write), `NSHealthClinicalHealthRecordsShareUsageDescription` (clinical records) | below API 34: `Unavailable` |
| `permission-health` | `HealthBackgroundPermission` | `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` | none | below API 34: `Unavailable`; iOS: `Granted` |
| `permission-health` | `HealthHistoryPermission` | `android.permission.health.READ_HEALTH_DATA_HISTORY` | none | below API 34: `Unavailable`; iOS: `Granted` |
| `permission-siri` | `SiriPermission` | none | `NSSiriUsageDescription`; Siri entitlement | Android: `Unavailable` |
| `permission-focus` | `FocusStatusPermission` | none | `NSFocusStatusUsageDescription`; Communication Notifications entitlement | Android: `Unavailable` |
| `permission-homekit` | `HomeKitPermission` | none | `NSHomeKitUsageDescription`; HomeKit entitlement | Android: `Unavailable` |
| `permission-storage` | `WriteExternalStoragePermission` | `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion="28"` | none | API 29+ and iOS: `Granted` |
| `permission-ranging` | `RangingPermission` | `RANGING` (API 36+) | none | below API 36 and iOS: `Unavailable` |
| `permission-ranging` | `UwbRangingPermission` | `UWB_RANGING` (API 31+, UWB hardware) | none | no UWB hardware and iOS: `Unavailable` |
| `permission-local-network` | `LocalNetworkPermission` | `ACCESS_LOCAL_NETWORK` (API 37+, targeting 37+) | `NSLocalNetworkUsageDescription` + `NSBonjourServices` | below API 37, targeting below 37: `Granted` |
| `permission-biometrics` | `BiometricsPermission` | `USE_BIOMETRIC` (normal, install-time) | `NSFaceIDUsageDescription` | no hardware or enrolment: `Unavailable` |
| `permission-personal-voice` | `PersonalVoicePermission` | none | none | Android and below iOS 17: `Unavailable` |
| `permission-game-center` | `GameCenterFriendsPermission` | none | `NSGKFriendListUsageDescription`; Game Center entitlement | Android and no Game Center player: `Unavailable` |
| `permission-image-capture` | `ImageCaptureContentsPermission` | none | none | Android and below iOS 14: `Unavailable` |
| `permission-image-capture` | `ImageCaptureControlPermission` | none | none | Android: `Unavailable` |
| `permission-wallet` | `WalletBackgroundPassesPermission` | none | none | Android and below iOS 26: `Unavailable` |
| `permission-sensorkit` | `SensorKitPermission` | none | none | Android: `Unavailable`; needs Apple-granted SensorKit entitlement |
| `permission-safety` | `CrashDetectionPermission` | none | none | Android and unsupported devices: `Unavailable`; entitlement by request |
| `permission-cellular-plan` | `CellularPlanStatusPermission` | none | none | Android and below iOS 27: `Unavailable`; entitlement from Apple |
| `permission-alarm` | `AlarmPermission` | none | `NSAlarmKitUsageDescription` | Android: `Granted`; below iOS 26: `Unavailable` |
| `permission-workout` | `WorkoutSchedulerPermission` | none | none | Android and below iOS 17: `Unavailable` |
| `permission-finance` | `FinanceKitPermission` | none | `NSFinancialDataUsageDescription`; FinanceKit entitlement | Android: `Unavailable` |
| `permission-screen-time` | `ScreenTimePermission` | none | none; Family Controls entitlement | Android: `Unavailable` |
| `permission-critical-messaging` | `CriticalMessagingPermission` | none | `NSCriticalMessagingUsageDescription`; critical-messaging entitlement | Android: `Unavailable` |
| `permission-trust-insights` | `TrustInsightsPermission` | none | none; Trust Insights entitlement | Android: `Unavailable` |
| `permission-wifi-sharing` | `WifiNetworkSharingPermission` | none | none; Wi-Fi Infrastructure entitlement | both: `Unavailable` |

These modules are not a permission of their own:

| Module | What it is |
|---|---|
| `dev.lowtide.permission:permission-core` | `Permission`, `PermissionStatus`, `PermissionController`: reading and requesting permissions. `PermissionFlow`: when an app has to explain something; the popup is left to the app. No Compose. |
| `dev.lowtide.permission:permission-ui-compose` | The Compose side: providing the controller to screens, and `rememberPermissionFlow`, a `PermissionFlow` that lives with a screen. |
| `dev.lowtide.permission:permission-test` | `FakePermissionController`, for the tests of an app. |
| `dev.lowtide.permission:permission-bom` | The version of all modules, to write down once. |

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
background access. On Android from API 30 that second step is a Settings page rather than a dialog,
and a refused upgrade reads the same `Limited` state so the UI can offer it again. On iOS the second
step is the system's Always upgrade prompt, which iOS shows once; after that only Settings is left.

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

### Modules with a Swift bridge

`permission-alarm`, `permission-workout`, `permission-finance`, `permission-screen-time`,
`permission-critical-messaging` and `permission-trust-insights` call Apple frameworks that exist
only in Swift. `permission-cellular-plan` and `permission-sensorkit` do it for a few names of iOS 27
that Kotlin 2.4 has no bindings for. Each keeps a small `@objc` bridge in its own Swift package under `<module>/swift`.
The `kmp-permission.swift-bridge` convention plugin (`build-logic/`) compiles it with `swiftc` for
every iOS target, and cinterop embeds the static library in the module's klib — the approach of
[RevenueCat's KMP SDK 3](https://www.revenuecat.com/blog/engineering/kmp-swift-gradle). An app adds
the Gradle dependency and nothing else: no Swift package, CocoaPods or Xcode project change.

- Frameworks newer than iOS 15 end up weak-linked, so the app still launches on older systems; the
  Swift code reaches them only behind `#available`.
- With a static Kotlin framework (`isStatic = true`) Xcode does the final link: the app target needs
  at least one Swift file (the KMP template's `iOSApp.swift` is enough) so Xcode links the Swift
  runtime.
- To edit a bridge, open `<module>/swift` in Xcode, or the sample's `iosApp.xcodeproj`, which lists
  the first six as local packages (referenced, not linked: the code already comes with the Kotlin
  framework). Running the app rebuilds the bridge through Gradle.
- Publishing needs Xcode with the iOS 27 SDK on the publishing machine.

### Not covered

- Android special app access (overlay, exact alarms, all files, usage stats and the like): these
  are Settings pages rather than runtime permissions, so no `Permission` object models them.
- The Android 17 contact picker: it needs no permission, so there is nothing to ask for.
- Nearby Interaction / UWB on iOS: there is no status API and no prompt of its own; a ranging
  session is authorized by exchanging the peer's `NIDiscoveryToken`.
- WiFiInfrastructure network sharing: authorization is per accessory and has no status API, so
  `WifiNetworkSharingPermission` reads `Unavailable` instead of pretending.

Published to GitHub Packages (`NguyenKhue/kmp-permission`) by pushing a tag
`v<version>` matching `version` in `build.gradle.kts`. GitHub Packages asks for a token even for a
public repository: a consumer adds the repository with a personal access token that has
`read:packages`:

```kotlin
repositories {
    maven("https://maven.pkg.github.com/NguyenKhue/kmp-permission") {
        credentials {
            username = providers.gradleProperty("gpr.user").orNull
            password = providers.gradleProperty("gpr.key").orNull
        }
    }
}
```

## Use it

```kotlin
dependencies {
    // The one version of all of them. In a multiplatform module: project.dependencies.platform(…)
    implementation(platform("dev.lowtide.permission:permission-bom:<version>"))
    implementation("dev.lowtide.permission:permission-core")
    implementation("dev.lowtide.permission:permission-ui-compose")
    // One per permission the app asks for, each its own module:
    implementation("dev.lowtide.permission:permission-camera")
    implementation("dev.lowtide.permission:permission-notifications")
    implementation("dev.lowtide.permission:permission-photos")
    implementation("dev.lowtide.permission:permission-location")
}
```

An app needs Kotlin 2.4 or newer, and `compileSdk` 36 or newer on Android.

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
before any framework is touched: iOS terminates the app when a framework prompts without one.

Only three modules use a "required reason" API: `permission-biometrics`, `permission-homekit` and
`permission-local-network` remember in `UserDefaults` that they have asked, because iOS does not say so.
An app with one of them lists `NSPrivacyAccessedAPICategoryUserDefaults` with the reason `CA92.1` in its
privacy manifest. `permission-location` remembers the same about the location in the background in an
empty file, which needs no entry. The others store nothing: iOS itself has `notDetermined`.

### Popups in the app's own style

The system prompt cannot be changed, but an app also has to say why it needs a permission, and what
to do once the system no longer asks. `PermissionFlow` decides when that
is due. How it looks and what it says is the app's: there is no dialog in the library, and no
Material dependency. A dialog, a bottom sheet or a banner all work the same way; the sample app shows
a dialog and a bottom sheet, with a switch between them.

```kotlin
val flow = rememberPermissionFlow(LocationPermission) { result ->
    if (result.status.isGranted) model.showPosition()
}
val shown by flow.prompt.collectAsState()
Button(onClick = flow::start) { Text("Where am I?") }

shown?.let { prompt ->
    MyAppSheet(                                  // any dialog, sheet or banner
        text = when (prompt.kind) {
            PermissionPrompt.Kind.Rationale -> "To tell you when to turn."
            PermissionPrompt.Kind.Upgrade -> "The approximate place is not enough for turns."
            PermissionPrompt.Kind.UpgradeInSettings -> "Turn on the precise location in Settings."
            PermissionPrompt.Kind.Settings -> "To tell you when to turn, turn on the location in Settings."
            PermissionPrompt.Kind.Restricted -> "Whoever manages this phone has blocked location."
        },
        button = when (prompt.action) {
            PermissionPrompt.Action.Ask -> "Continue"
            PermissionPrompt.Action.OpenSettings -> "Open Settings"
            PermissionPrompt.Action.None -> null
        },
        onButton = flow::confirm,
        onDismiss = flow::dismiss,
    )
}
```

| When the user taps the button | What happens |
|---|---|
| Never asked | The system prompt, with no popup before it. A refusal is left alone. |
| Anything the system may ask for, with `explainFirst = true` | `Rationale`, then the system prompt. Closing the popup asks nothing. |
| Refused once (Android) | `Rationale`, then the system prompt. |
| Closed the prompt without choosing | Nothing right after it. The next tap asks again. |
| Gave a part the system can still extend (approximate location on Android) | `Upgrade` once; keeping the part is respected. Then `UpgradeInSettings`. |
| Gave a part the system does not ask about again (some photos or contacts, approximate location with `LocationPermission` on iOS) | Nothing right after the choice. On the next tap `UpgradeInSettings`. |
| Refused for good, or switched off in Settings so that the system shows nothing (Android) | `Settings`, and no other popup before it. |
| Came back from Settings (`flow.resume()`) | Allowed there: the result. "Ask every time" chosen: the system prompt. Nothing changed: no popup until the next tap. With `explainFirst` the same, and a `Rationale` only for one that reads as new or refused once by now. |
| Blocked by a parent or an administrator | `Restricted`, without a Settings button. |

What the user meets, situation by situation:

![Asking for a permission on Android](docs/permission-flow-android.svg)

![Asking for a permission on an iPhone](docs/permission-flow-ios.svg)

Each `start()` ends in exactly one `onResult`, after the last popup. `result.status` says where the
permission stands, `result.end` what the user did last. A feature that needs the permission looks at
the status; one that goes on either way looks at the end:

```kotlin
val flow = rememberPermissionFlow(NotificationsPermission, explainFirst = true) { result ->
    // Without notifications the ride only shows less. But who is in Settings now has not decided.
    if (result.end != PermissionResult.End.OpenedSettings) model.startRide()
}
```

| `result.end` | When |
|---|---|
| `Answered` | The system has its answer, a new one or the one it already had. |
| `Dismissed` | The user closed the app's popup. |
| `OpenedSettings` | The user went to Settings from the app's popup. `flow.resume()` goes on when they are back. |

**Back from Settings.** Call `resume()` whenever the screen resumes. It does something only after Settings that this
flow has opened, and then ends in an `onResult` of its own, so the user need not tap the button again:

```kotlin
LifecycleResumeEffect(flow) {
    flow.resume()
    onPauseOrDispose {}
}
```

**Several permissions for one feature.** A video needs the camera and the microphone. Give the flow
both: one popup explains them, the system asks for one after the other, and there is one result.

```kotlin
val flow = rememberPermissionFlow(listOf(CameraPermission, MicrophonePermission), explainFirst = true) { result ->
    if (result.status.isGranted) model.record()                                    // both are there
    else if (result.statuses[CameraPermission]?.isGranted == true) model.recordWithoutSound()
}
```

`prompt.permissions` says which of them the popup is about, because the user may refuse only one.
After a refusal the system still asks for the other. Do not ask for permissions together that belong
to different features; each has its own moment. Without a flow,
`controller.request(listOf(CameraPermission, MicrophonePermission))` returns the status of each.

**Without Compose, or beyond one screen**, make the flow yourself, for example in a ViewModel. Its
`prompt` is a `StateFlow`, so anything that can collect one can show the popup:

```kotlin
val flow = PermissionFlow(controller, LocationPermission, viewModelScope) { result -> /* … */ }
```

**The popup's buttons.** Call the main one "Continue", not "Allow", which is the system's own button.
[Google](https://developer.android.com/training/permissions/requesting) wants a way out of the app's
popup on Android ("Not now"). [Apple](https://developer.apple.com/design/human-interface-guidelines/privacy)
wants only the one button there on iOS when the system prompt comes next.

- `explainFirst` is for a button that does not say itself why it needs the permission, and for where
  [Google Play](https://support.google.com/googleplay/android-developer/answer/10144311) wants the explanation before the
  system prompt, such as the location in the background: with it no system prompt comes without the app's popup.
  It is one tap more, but a "not now" in the app's popup costs none of the few times the system asks.
  The popup that leads to Settings counts too: for what was refused for good, Android is asked at once when the user is
  back, and shows its prompt only after "Ask every time". So let the `Settings` popup also say what the permission is for.
  The location in the background always has a popup of its own before it, because Android asks for the one in the
  foreground first.
  One case keeps two popups, `Rationale` and then `Settings`: somebody who had allowed it and switched it off in
  Settings reads `NotDetermined` on Android until the system was asked. Without `explainFirst` there is only `Settings`.
  The same once for a part (approximate location) where the system no longer asks for the rest.
- "Open Settings" goes to the page where that permission can be changed: the app's notifications
  for `NotificationsPermission`, the app's own page for the rest. `onOpenSettings` is for an app
  that has to do more than that.
- The flow of `rememberPermissionFlow` ends with its screen. An open popup survives a rotation, but
  the result of a system prompt that is up during one is lost; a request that has to outlive the
  screen belongs to a `PermissionFlow` in a ViewModel's scope.
- Without the flow, `PermissionController.ask` returns the status together with `isAnswered`, whether the
  user chose something, and `isShown`, whether the system showed its prompt at all. Android does not say the
  latter; the library takes a refusal that changed nothing and came at once (within 0.7 seconds, or 1.5
  after a refusal) for a system that showed nothing.
- iOS does not say whether it shows the prompt for the location in the background, and ignores that request after
  "Allow Once". The flow then ends without a popup, and the next tap leads to Settings. The prompt may also still be
  open when the result comes; read the status again when the app becomes active.

**The status without waiting.** `status()` suspends, because some iOS frameworks answer through a
callback. `statusNow()` does not, for the first frame of a screen or a service that has to decide
before it starts. It is null when the system does not say it at once:

```kotlin
if (controller.statusNow(LocationPermission)?.isGranted == true) startRide()
```

| `statusNow()` | Android | iOS |
|---|---|---|
| On the main thread | Always a status | Null for notifications, Health, HomeKit, local network, Game Center friends, cellular plan and the four that ask through a waiting Swift framework (workout, finance, critical messaging, trust insights) |
| On another thread | `Granted`, `Limited`, `Unavailable` and `Restricted`; null when it was refused or never asked | Null |

**Adopting the library in an app that already has users.** Android does not say that a permission
was refused for good before the library was there: it reads `NotDetermined` until the first request,
which shows no dialog and reads `PermanentlyDenied`. `PermissionFlow` leads such a user straight to
`Settings`, so no tap is without effect.

### Test it

`permission-test` has a `FakePermissionController` with a pretended system and user behind it, so the
test of a screen or a ViewModel needs no device:

```kotlin
val permissions = FakePermissionController(CameraPermission to PermissionStatus.Denied)
permissions.user = { FakeAnswer.Refuse }

screen.tapRecord()

assertEquals(listOf(CameraPermission), permissions.prompted)
```

It asks as Android does, where the second refusal is the last one; `asksOnlyOnce = true` makes it ask
as iOS does, where the first one is, and a part once given is not asked about again.

## Build

```bash
./gradlew build
```

Android host tests only: `./gradlew testAndroidHostTest`. iOS: `./gradlew iosSimulatorArm64Test`.

## Sample app

`sample/` is an example app that uses the modules as project dependencies; it is never published.
It lists every permission object with its status and its Request / Settings buttons; Request goes
through `PermissionFlow`, with an `AlertDialog` as the popup. On Android it
runs on the real controller installed by `SampleApplication` and declares every permission from the
table; on iOS it runs on `PermissionsIos.controller` through `LocalPermissionController`, with every
purpose string in `sample/iosApp/iosApp/Info.plist`.

| Path | What it is |
|---|---|
| `sample/shared` | The Compose screen (commonMain) and the iOS entry point `MainViewController()`. |
| `sample/androidApp` | Android host: `./gradlew :sample:androidApp:installDebug`. |
| `sample/iosApp` | Xcode project hosting it on iOS; its build phase runs `:sample:shared:embedAndSignAppleFrameworkForXcode`. |

## License

[MIT](LICENSE)
