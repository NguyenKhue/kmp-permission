# iOS privacy permission (authorization) catalog, iOS 15 to iOS 27.x (as of December 2026)

How to read these notes:
- **[V]** means I fetched and checked it in this session (Apple doc JSON, WWDC transcript, forum or blog page).
- **[K]** means it comes from long-stable Apple API knowledge that I did not re-fetch this session. The link points to the canonical Apple doc page, but I did not open that page. The writer can trust [K] items about well-known API shapes. Per-case "introduced in" versions marked [K] should be checked against the SDK headers before being quoted as exact.
- **UNCERTAIN** marks claims that need confirmation before the library relies on them.
- **Release dates.** iOS 26 shipped September 2025. iOS 27.0 shipped 2026-09-14 (build 24A437). iOS 27.2 shipped 2026-10-26 (build 24B119). Source for the 27.x dates: [blakecrosley iOS 27 release notes](https://blakecrosley.com/blog/ios-27-release-notes) and [EU tracking prompt post](https://blakecrosley.com/blog/eu-tracking-prompt-ios-27-2). These are third-party, but they quote Apple release notes **[V]**.

---

## 1. Per-permission catalog: status API, enum cases, request API, Info.plist key, missing-key behavior, one-shot prompt, partial modes

### Takeaway
iOS has roughly 25 separate user-facing authorizations. Each one has its own status enum, and there is no unified API. Several have no readable status at all: Local Network, Nearby Interaction, NFC and Face ID. Several trigger the prompt by side effect rather than an explicit request: Bluetooth, Motion, HomeKit, Local Network and Nearby Interaction. Nearly every prompt can be shown only once per install. Partial modes exist for:
- Photos (`limited`, iOS 14)
- Location (`reducedAccuracy`, iOS 14; WhenInUse vs Always)
- Contacts (`limited`, iOS 18)
- Calendar (`writeOnly`, iOS 17)
- Notifications (`provisional`, iOS 12; `ephemeral`, iOS 14)
- HealthKit (per type; "limited history" iOS 27)

### Cited Findings

#### Camera (AVFoundation)
- Status: `AVCaptureDevice.authorizationStatus(for: .video)` returns `AVAuthorizationStatus`, with cases `notDetermined`, `restricted`, `denied`, `authorized` (all since iOS 7). Request: `AVCaptureDevice.requestAccess(for: .video, completionHandler: (Bool) -> Void)`, plus the Swift `async` overload `await AVCaptureDevice.requestAccess(for:) -> Bool`. The completion runs on an arbitrary queue, so hop to the main thread before touching UI. Calling from any thread is allowed. — [K] [AVCaptureDevice](https://developer.apple.com/documentation/avfoundation/avcapturedevice/authorizationstatus(for:))
- Info.plist: `NSCameraUsageDescription`. If it is missing, the system terminates the app with a TCC privacy-violation crash (`TCC_CRASHING_DUE_TO_PRIVACY_VIOLATION`, the same class of crash seen for other missing usage strings) as soon as camera access is attempted. — [V] [Apple forum: TCC_CRASHING_DUE_TO_PRIVACY_VIOLATION](https://developer.apple.com/forums/thread/732651); [K] [NSCameraUsageDescription](https://developer.apple.com/documentation/bundleresources/information-property-list/nscamerausagedescription)
- The prompt is shown once. After that, `requestAccess` returns the stored answer immediately without UI. There is no partial mode. — [K]

#### Microphone (AVFAudio)
- **iOS 17+:** `AVAudioApplication.shared.recordPermission` returns `AVAudioApplication.recordPermission`, with cases `undetermined`, `granted`, `denied`. Request: `AVAudioApplication.requestRecordPermission(completionHandler: (Bool) -> Void)`, a class method (ObjC `requestRecordPermissionWithCompletionHandler:`). There is also an async form, `await AVAudioApplication.requestRecordPermission()`. — [V] [Apple doc JSON AVAudioApplication.recordPermission](https://developer.apple.com/documentation/avfaudio/avaudioapplication/recordpermission-swift.enum). The page does not state the minimum iOS version. iOS 17.0 is the known introduction **[K]**.
- **iOS ≤16:** `AVAudioSession.sharedInstance().recordPermission` (`AVAudioSession.RecordPermission`: `undetermined`/`denied`/`granted`) and `requestRecordPermission(_:)`. Both are deprecated in iOS 17 in favour of AVAudioApplication. — [K] [AVAudioSession.recordPermission](https://developer.apple.com/documentation/avfaudio/avaudiosession/recordpermission-swift.property)
- `AVCaptureDevice.authorizationStatus(for: .audio)` reads the same TCC record. It is an alternative that has the `restricted` case, which the AVAudio enums lack. — [K]
- Info.plist: `NSMicrophoneUsageDescription`. A missing key crashes the app. — [V] [forum list of kill/crash categories](https://developer.apple.com/forums/thread/64740); [K]

#### Photos (PhotoKit)
- Status: `PHPhotoLibrary.authorizationStatus(for: PHAccessLevel)` (iOS 14) returns `PHAuthorizationStatus`, with cases `notDetermined`, `restricted`, `denied`, `authorized`, and `limited` (iOS 14). Access levels are `.readWrite` and `.addOnly`.
  - The legacy `authorizationStatus()` and `requestAuthorization(_:)` without a level are deprecated. They report `.authorized` when the real state is `.limited`.
  - Request: `PHPhotoLibrary.requestAuthorization(for:handler:)` (iOS 14), plus the async `requestAuthorization(for:) async -> PHAuthorizationStatus`. The handler runs on an arbitrary queue.
  - [K] [PHPhotoLibrary](https://developer.apple.com/documentation/photokit/phphotolibrary)
- Limited mode:
  - `PHPhotoLibrary.shared().presentLimitedLibraryPicker(from: UIViewController)` (iOS 14) lets the user edit the selection.
  - `presentLimitedLibraryPicker(from:completionHandler:)` (iOS 15) returns the newly selected identifiers.
  - The Info.plist key `PHPhotoLibraryPreventAutomaticLimitedAccessAlert` = YES suppresses the system's automatic "select more photos" re-prompt.
  - `.addOnly` never has a `limited` state.
  - [K] [Delivering an enhanced privacy experience in your photos app](https://developer.apple.com/documentation/photokit/delivering-an-enhanced-privacy-experience-in-your-photos-app)
- Info.plist: `NSPhotoLibraryUsageDescription` (read/write) and `NSPhotoLibraryAddUsageDescription` (add-only, iOS 11). A missing key crashes the app. — [V] [forum thread 64740](https://developer.apple.com/forums/thread/64740) (Photos is listed among TCC categories); [K]
- **`PHPickerViewController` (iOS 14) and SwiftUI `PhotosPicker` (iOS 16) need no permission.** They run out of process. — [K] [PHPickerViewController](https://developer.apple.com/documentation/photosui/phpickerviewcontroller)
- **iOS 18 changed the first-run prompt** into a two-step flow where the user picks photos or chooses full access. UNCERTAIN on exact wording; the API is unchanged. — [K]
- **iOS 27:** `PHAssetResource.originalFilename` is deprecated (iOS 9 to 27) in favour of `filename`. This is not a permission change. — [V] [iOS 27.0 release notes summary](https://blakecrosley.com/blog/ios-27-release-notes)

#### Location (Core Location)
- **Status.** `CLLocationManager().authorizationStatus` is an instance property since iOS 14; the class method `CLLocationManager.authorizationStatus()` is deprecated in iOS 14. `CLAuthorizationStatus` has the cases:
  - `notDetermined`, `restricted`, `denied`, `authorizedAlways`, `authorizedWhenInUse`
  - `authorized`, which is macOS-only and deprecated
  - [K] [CLLocationManager.authorizationStatus](https://developer.apple.com/documentation/corelocation/cllocationmanager/authorizationstatus)
- **Accuracy.** `accuracyAuthorization` returns `CLAccuracyAuthorization` (`fullAccuracy`, `reducedAccuracy`), iOS 14.
  - `requestTemporaryFullAccuracyAuthorization(withPurposeKey:completion:)` (iOS 14, plus an async variant) needs `NSLocationTemporaryUsageDescriptionDictionary`.
  - The Info.plist key `NSLocationDefaultAccuracyReduced` makes reduced accuracy the default.
  - [K] [requestTemporaryFullAccuracyAuthorization](https://developer.apple.com/documentation/corelocation/cllocationmanager/requesttemporaryfullaccuracyauthorization(withpurposekey:completion:))
- **Request.** `requestWhenInUseAuthorization()` and `requestAlwaysAuthorization()` have no completion handler. The result arrives through `locationManagerDidChangeAuthorization(_:)` (iOS 14), which replaces the deprecated `didChangeAuthorization status:`.
  - The CLLocationManager must be created on a thread with an active run loop, normally the main thread.
  - The delegate also fires once right after the manager is created.
  - [K] [CLLocationManagerDelegate](https://developer.apple.com/documentation/corelocation/cllocationmanagerdelegate/locationmanagerdidchangeauthorization(_:))
- **Info.plist keys and missing-key behavior.**
  - Keys: `NSLocationWhenInUseUsageDescription`; `NSLocationAlwaysAndWhenInUseUsageDescription` (iOS 11+, required for Always). The legacy `NSLocationAlwaysUsageDescription` is for iOS ≤10.
  - **A missing key does not crash.** The request is silently ignored: the status stays `notDetermined` and the console logs a warning.
  - [K] [Requesting authorization to use location services](https://developer.apple.com/documentation/corelocation/requesting-authorization-to-use-location-services)
- **Upgrade from WhenInUse to Always.**
  - After WhenInUse is granted, `requestAlwaysAuthorization()` shows the upgrade prompt once.
  - If `requestAlwaysAuthorization()` is called from `notDetermined`, the user sees the WhenInUse prompt and the app gets **"provisional Always"** (iOS 13+). The system later asks the user, at a time it chooses, whether to keep Always.
  - UNCERTAIN: which status value the app reads during the provisional phase (I believe `authorizedAlways` while in use; verify against the WWDC19 "What's New in Core Location" session).
  - [K]
- **iOS 17.** `CLLocationUpdate.liveUpdates()` (async sequence) and `CLMonitor` (replaces region monitoring). Both implicitly request authorization when first iterated. — [K] [WWDC23 Discover streamlined location updates](https://developer.apple.com/videos/play/wwdc2023/10180/)
- **iOS 18.** `CLServiceSession` declares authorization intent:
  - `CLServiceSession(authorization: .none / .whenInUse / .always, fullAccuracyPurposeKey:)`.
  - Its async `diagnostics` stream reports `CLServiceSession.Diagnostic` flags such as `authorizationDenied`, `authorizationDeniedGlobally`, `authorizationRestricted`, `insufficientlyInUse`, `alwaysAuthorizationDenied`, `fullAccuracyDenied`, `authorizationRequestInProgress` and `serviceSessionRequired`. `CLLocationUpdate` gains similar diagnostics.
  - The Info.plist key `NSLocationRequireExplicitServiceSession` turns off implicit sessions, so `liveUpdates`/`CLMonitor` will not prompt on their own.
  - [K] [WWDC24 What's new in location authorization](https://developer.apple.com/videos/play/wwdc2024/10212/). The Apple doc JSON for CLServiceSession returned 404 when fetched; UNCERTAIN on exact flag spellings, so check the SDK.
- **iOS 27.** On *supervised/managed* devices, MDM `Privacy` defaults can cover `Location` and `LocationAccuracy` (see section 5). No public Core Location API change was found. — [V] [WWDC26 search summary / Apple deployment guide](https://support.apple.com/en-ca/guide/deployment/depd567c9ffa/web)

#### Notifications (UserNotifications)
- **Status.** `UNUserNotificationCenter.current().getNotificationSettings(completionHandler:)`, or the async `notificationSettings()`, returns `UNNotificationSettings`. Its `.authorizationStatus` is a `UNAuthorizationStatus`:
  - `notDetermined`, `denied`, `authorized` (iOS 10)
  - `provisional` (iOS 12)
  - `ephemeral` (iOS 14, App Clips only)
  - [K] [UNAuthorizationStatus](https://developer.apple.com/documentation/usernotifications/unauthorizationstatus)
- **Request.** `requestAuthorization(options:completionHandler: (Bool, Error?) -> Void)`, plus the async `requestAuthorization(options:) async throws -> Bool`.
  - `UNAuthorizationOptions`: `badge`, `sound`, `alert`, `carPlay` (iOS 10); `criticalAlert`, `providesAppNotificationSettings`, `provisional` (iOS 12); `announcement` (iOS 13, deprecated iOS 15); `timeSensitive` (iOS 15, deprecated; time-sensitive now needs only the entitlement `com.apple.developer.usernotifications.time-sensitive`).
  - `UNNotificationSettings` also exposes `criticalAlertSetting`, `timeSensitiveSetting` (iOS 15), `scheduledDeliverySetting` (iOS 15), `directMessagesSetting` (iOS 15), `alertSetting`, `badgeSetting`, `soundSetting` and `lockScreenSetting`.
  - [K] [UNAuthorizationOptions](https://developer.apple.com/documentation/usernotifications/unauthorizationoptions)
- **Info.plist.** There is no usage-description key and no crash risk.
- **Prompt rules.** The prompt is shown once. Requesting `.provisional` shows no prompt and grants quiet delivery. A later non-provisional request from the `provisional` state *does* show the prompt once.
- **Critical alerts.** They need the Apple-granted entitlement `com.apple.developer.usernotifications.critical-alerts` plus the `.criticalAlert` option, which shows a separate prompt. — [K]
- **iOS 27.** The iOS 27.0 release notes are quoted as saying critical alerts are "automatically turned on for any apps that request your permission to enable notifications" (listed as a resolved issue). UNCERTAIN: this probably applies only to entitled apps. — [V] [iOS 27.0 release notes summary](https://blakecrosley.com/blog/ios-27-release-notes)

#### Contacts (Contacts / ContactsUI)
- **Status.** `CNContactStore.authorizationStatus(for: .contacts)` returns `CNAuthorizationStatus`, with cases `notDetermined`, `restricted`, `denied`, `authorized`, `limited`. The enum dates from iOS 9; `limited` was added in **iOS 18** [K].
  - Apple's definition of `limited`: "The app has access to a limited subset of contacts, chosen by the person using the app." — [V] [Apple doc JSON CNAuthorizationStatus](https://developer.apple.com/documentation/contacts/cnauthorizationstatus)
- **Request.** `CNContactStore().requestAccess(for: .contacts, completionHandler: (Bool, Error?) -> Void)`, plus the async `requestAccess(for:) async throws -> Bool`. The completion runs on an arbitrary queue.
- **iOS 18 limited-access helpers.**
  - `ContactAccessButton` (SwiftUI, ContactsUI) lets a limited-access app add individual contacts to its allowed set inline.
  - The `.contactAccessPicker(isPresented:completionHandler:)` modifier shows the picker to expand the set.
  - [K] [WWDC24 Meet the Contact Access Button](https://developer.apple.com/videos/play/wwdc2024/10121/)
- **Info.plist.** `NSContactsUsageDescription`. A missing key crashes the app. — [V] [forum thread 64740](https://developer.apple.com/forums/thread/64740) lists Contacts/Address Book.
- **No permission needed.** `CNContactPickerViewController` runs out of process. — [K]

#### Calendar and Reminders (EventKit)
- **Status.** `EKEventStore.authorizationStatus(for: .event / .reminder)` returns `EKAuthorizationStatus`, with cases `notDetermined`, `restricted`, `denied`, `fullAccess`, `writeOnly`.
  - `authorized` is now a *deprecated static value*, not a case. `fullAccess` and `writeOnly` are iOS 17 [K]; `fullAccess` shares the raw value of the old `authorized`.
  - [V] [Apple doc JSON EKAuthorizationStatus](https://developer.apple.com/documentation/eventkit/ekauthorizationstatus)
- **Request (iOS 17+).** `requestFullAccessToEvents(completion:)`, `requestWriteOnlyAccessToEvents(completion:)`, `requestFullAccessToReminders(completion:)`, plus async variants. `requestAccess(to:completion:)` is deprecated in iOS 17.
  - There is no write-only option for Reminders.
  - [V] same page, which also lists the keys `NSCalendarsFullAccessUsageDescription`, `NSCalendarsWriteOnlyAccessUsageDescription`, `NSRemindersFullAccessUsageDescription`
- **Legacy keys.** `NSCalendarsUsageDescription` and `NSRemindersUsageDescription` are still needed when running on iOS ≤16. — [K] [TN3153 / Accessing the event store](https://developer.apple.com/documentation/eventkit/accessing-the-event-store)
- **Upgrade path.** Write-only can later be upgraded by calling `requestFullAccessToEvents`, which shows the prompt once more. — [K]
- **No permission needed.** `EKEventEditViewController` on iOS 17+ runs out of process, so an app that only adds events through the system UI needs no permission at all. — [K] [WWDC23 Discover Calendar and EventKit](https://developer.apple.com/videos/play/wwdc2023/10052/)
- **Missing iOS 17 key.** UNCERTAIN whether this crashes or makes the request fail with an error and no prompt. I believe the request fails without a prompt; verify on device.

#### Bluetooth (Core Bluetooth)
- **Status.** `CBManager.authorization` is a class property since iOS 13.1; the iOS 13.0 instance property is deprecated. `CBManagerAuthorization` has the cases `notDetermined`, `restricted`, `denied`, `allowedAlways`. — [K] [CBManager.authorization](https://developer.apple.com/documentation/corebluetooth/cbmanager/authorization-swift.type.property)
- **Request.** There is no request API. **The prompt is triggered by instantiating `CBCentralManager` or `CBPeripheralManager`.** The result arrives via `centralManagerDidUpdateState(_:)`, where `state == .unauthorized`. — [K]
- **Info.plist.** `NSBluetoothAlwaysUsageDescription` (iOS 13). `NSBluetoothPeripheralUsageDescription` is the legacy key and is deprecated. A missing key crashes the app. — [K]
- **iOS 18: AccessorySetupKit.**
  - `ASAccessorySession` plus `showPicker(for:)` pairs a Bluetooth or Wi-Fi accessory through a system picker. Apps that use it get access to that accessory only, without the Bluetooth or Local Network prompts.
  - Info.plist keys: `NSAccessorySetupKitSupports`, plus Bluetooth service/company-ID or Wi-Fi SSID declarations.
  - [K] [WWDC24 Meet AccessorySetupKit](https://developer.apple.com/videos/play/wwdc2024/10203/)

#### Motion and Fitness (Core Motion)
- **Status.** `CMMotionActivityManager.authorizationStatus()` (iOS 11), also on `CMPedometer`, returns `CMAuthorizationStatus` with cases `notDetermined`, `restricted`, `denied`, `authorized`.
- **Request.** There is none; the prompt is triggered by the first query or update call (`queryActivityStarting`, `startActivityUpdates`, `CMPedometer.queryPedometerData`).
- **Info.plist.** `NSMotionUsageDescription`. A missing key crashes the app. — [K] [CMMotionActivityManager](https://developer.apple.com/documentation/coremotion/cmmotionactivitymanager)
- **Kill on watchOS grant.** A 2026 forum report says that granting Motion & Fitness on watchOS SIGKILLs the foreground iOS companion app. — [V] [Apple forum 827112](https://developer.apple.com/forums/thread/827112) (search result title only)

#### Speech recognition (Speech)
- **Status and request.** `SFSpeechRecognizer.authorizationStatus()` returns `SFSpeechRecognizerAuthorizationStatus` (`notDetermined`, `denied`, `restricted`, `authorized`). `SFSpeechRecognizer.requestAuthorization(_ handler:)` (iOS 10) has its handler called on an arbitrary queue.
- **Info.plist.** `NSSpeechRecognitionUsageDescription`, plus the microphone key for live audio. A missing key crashes the app. — [K] [SFSpeechRecognizer](https://developer.apple.com/documentation/speech/sfspeechrecognizer)
- **iOS 26.** It adds `SpeechAnalyzer`/`SpeechTranscriber` (on-device). UNCERTAIN whether these require speech-recognition authorization (I believe on-device `SpeechTranscriber` does not; verify).

#### Media and Apple Music
- **Media library.** `MPMediaLibrary.authorizationStatus()` returns `MPMediaLibraryAuthorizationStatus` (`notDetermined`, `denied`, `restricted`, `authorized`). Request: `MPMediaLibrary.requestAuthorization(_:)` (iOS 9.3).
- **MusicKit for Swift.** `MusicAuthorization.currentStatus` and `await MusicAuthorization.request()` (iOS 15) return the same four cases.
- **Info.plist.** `NSAppleMusicUsageDescription`. A missing key crashes the app. — [K] [MPMediaLibrary](https://developer.apple.com/documentation/mediaplayer/mpmedialibrary)

#### HealthKit
- **Status (write only).** `HKHealthStore().authorizationStatus(for: HKObjectType)` returns `HKAuthorizationStatus` (`notDetermined`, `sharingDenied`, `sharingAuthorized`). This reports **write (share) permission only**.
  - **Read permission is never revealed.** A denied read looks like "no data".
  - `getRequestStatusForAuthorization(toShare:read:)` (iOS 12) returns `HKAuthorizationRequestStatus` (`unknown`, `shouldRequest`, `unnecessary`), which tells whether the sheet would be shown.
- **Request.** `requestAuthorization(toShare:read:completion:)` plus an async variant. It shows the per-type Health sheet, and the sheet re-appears only for types not yet asked about.
- **Requirements.** The HealthKit entitlement and capability, plus `NSHealthShareUsageDescription` (read) and `NSHealthUpdateUsageDescription` (write). A missing key throws an exception and crashes the app.
- **Per-object authorization (iOS 17).** `requestPerObjectReadAuthorization(for:predicate:completion:)` is used, for example, for vision prescriptions.
- [K] [Authorizing access to health data](https://developer.apple.com/documentation/healthkit/authorizing-access-to-health-data)
- **iOS 27: limited history.**
  - Users can grant "limited history" or "full history" (shown as "Past 30 Days and Future Data" vs "All Recorded Data and Future Data").
  - New API: `HKHealthStore.earliestAuthorizedSampleDate(for:)` (iOS 27.0) returns the earliest readable date per sample type. Apple says time-bound authorization applies only to sample types.
  - **Full and denied access remain indistinguishable** (no entry in the result in both cases).
  - [V] [iOS 27 release notes summary](https://blakecrosley.com/blog/ios-27-release-notes); [V] search summary of [Apple doc earliestAuthorizedSampleDate](https://developer.apple.com/documentation/healthkit/hkhealthstore/earliestauthorizedsampledate(for:)) and [forum "iOS 27 Health permissions"](https://developer.apple.com/forums/thread/842499). The doc JSON URL returned 404, so the doc text was seen only via the search snippet.
- **Health data access counts.** A forum thread discusses the "access count" now shown in the iOS privacy prompt. — [V] [forum 859671](https://developer.apple.com/forums/thread/859671) (title only)

#### App Tracking Transparency
- **Status.** `ATTrackingManager.trackingAuthorizationStatus` returns `ATTrackingManager.AuthorizationStatus` (`notDetermined`, `restricted`, `denied`, `authorized`). The class is iOS 14.0; enforcement started with iOS 14.5. — [V] [Apple doc JSON ATTrackingManager](https://developer.apple.com/documentation/apptrackingtransparency/attrackingmanager) (class availability iOS 14.0)
- **Request.** `requestTrackingAuthorization(completionHandler:)`, plus async. **The prompt shows only while the app is `UIApplication.State.active`.** If called earlier (for example in `didFinishLaunching`), it returns `notDetermined` without UI. — [K]
- **iOS 27.2 (shipped 2026-10-26): EU expanded prompt.**
  - New API: `requestTrackingAuthorization(preferExpandedInterface:additionalInformationAction:completionHandler:)` (ObjC `requestTrackingAuthorizationPreferringExpandedInterface:…`). It shows a full-page sheet with an optional "Additional Information" button. — [V] [Apple doc JSON ATTrackingManager](https://developer.apple.com/documentation/apptrackingtransparency/attrackingmanager)
  - The sheet is mandatory in FR, DE, IT, PL and RO (even for the old call), and opt-in elsewhere in the EU.
  - **EU users are re-prompted yearly.**
  - Tapping "Additional Information" returns `notDetermined`.
  - A concurrent request while a prompt is pending returns `notDetermined` immediately.
  - New optional key `NSUserTrackingMarkdownUsageDescription`; `NSUserTrackingUsageDescription` is still required.
  - No new status cases.
  - [V] [blakecrosley EU tracking prompt](https://blakecrosley.com/blog/eu-tracking-prompt-ios-27-2) (third-party, quoting Apple headers and release notes)
- **Info.plist.** `NSUserTrackingUsageDescription`. A missing key crashes the app. — [K]

#### Local Network (iOS 14)
- **No status API and no request API.**
  - The prompt is triggered by the first Bonjour browse/advertise or by unicast/multicast traffic to local addresses.
  - `NWBrowser`/`NWConnection` enter `.waiting` with a DNS-SD `PolicyDenied` (-65570) error when denied. UNCERTAIN on the exact code.
- **Info.plist.** `NSLocalNetworkUsageDescription` (if missing, a generic default text is shown; no crash) and `NSBonjourServices` (the service types must be listed, or browsing fails).
- **Multicast.** Raw multicast/broadcast needs the entitlement `com.apple.developer.networking.multicast`.
- [K] [TN3179 Understanding local network privacy](https://developer.apple.com/documentation/technotes/tn3179-understanding-local-network-privacy)

#### Face ID / Touch ID (LocalAuthentication)
- **No authorization-status enum.** `LAContext().canEvaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, error:)` plus `biometryType` stand in for one. A denied Face ID permission surfaces as `LAError.biometryNotAvailable`.
- **Prompt.** The first `evaluatePolicy` on a Face ID device shows the "Allow app to use Face ID" prompt once.
- [K] [LAContext](https://developer.apple.com/documentation/localauthentication/lacontext)
- **Info.plist.** `NSFaceIDUsageDescription`. A missing key **crashes on a real device** (simulator shows a warning instead). On iOS 17 beta, even `canEvaluatePolicy` produced a privacy-violation crash. A defensive pattern is to check `Bundle.main` for the key first. — [V] [Apple forum 86779](https://developer.apple.com/forums/thread/86779); [Apple forum 732651](https://developer.apple.com/forums/thread/732651); [Capacitor biometric plugin source](https://cdn.jsdelivr.net/npm/@aparajita/capacitor-biometric-auth@10.0.0/ios/Sources/BiometricAuthNative/BiometricAuthNative.swift). There is no Apple doc statement; these are developer reports.

#### Siri (Intents)
- **Status and request.** `INPreferences.siriAuthorizationStatus()` returns `INSiriAuthorizationStatus` (`notDetermined`, `restricted`, `denied`, `authorized`). `INPreferences.requestSiriAuthorization(_:)` (iOS 10).
- **Requirements.** `NSSiriUsageDescription` and the Siri entitlement.
- **App Intents.** App Intents / App Shortcuts (iOS 16+) need **no** authorization.
- [K] [INPreferences](https://developer.apple.com/documentation/intents/inpreferences)

#### HomeKit
- **Status.** `HMHomeManager().authorizationStatus` (iOS 13) is an `HMHomeManagerAuthorizationStatus` **OptionSet**: `determined`, `restricted`, `authorized`. It is not an enum.
- **Prompt.** Triggered by creating `HMHomeManager`. Changes arrive through `homeManager(_:didUpdate:)`.
- **Info.plist.** `NSHomeKitUsageDescription`, plus the entitlement. A missing key crashes the app.
- [K] [HMHomeManager](https://developer.apple.com/documentation/homekit/hmhomemanager)

#### NFC (Core NFC)
- **No privacy permission or status.** Each `NFCNDEFReaderSession`/`NFCTagReaderSession` shows the system scan sheet. Availability is checked with `readingAvailable`.
- **Requirements.** The entitlement plus `NFCReaderUsageDescription`.
- [K] [Core NFC](https://developer.apple.com/documentation/corenfc)

#### Nearby Interaction
- **No status API.** The prompt is shown on `NISession.run(_:)`; denial invalidates the session with `NIError.userDidNotAllow`.
- **Info.plist.** `NSNearbyInteractionUsageDescription` (iOS 15+); `NSNearbyInteractionAllowOnceUsageDescription` was the iOS 14 variant, where the prompt was shown each session.
- [K] [Nearby Interaction](https://developer.apple.com/documentation/nearbyinteraction)

#### Focus status (Intents, iOS 15)
- **Status and request.** `INFocusStatusCenter.default.authorizationStatus` returns `INFocusStatusAuthorizationStatus` (`notDetermined`, `restricted`, `denied`, `authorized`). `requestAuthorization(completionHandler:)`.
- **Requirements.** `NSFocusStatusUsageDescription` and the Communication Notifications capability.
- [K] [INFocusStatusCenter](https://developer.apple.com/documentation/intents/infocusstatuscenter)

#### SensorKit (research only)
- **Status and request.** `SRSensorReader(sensor:).authorizationStatus` returns `SRAuthorizationStatus` (`notDetermined`, `authorized`, `denied`). `SRSensorReader.requestAuthorization(sensors:completion:)` shows a multi-sensor sheet.
- **Requirements.** The entitlement plus `NSSensorKitUsageDescription`, `NSSensorKitPrivacyPolicyURL` and `NSSensorKitUsageDetail`.
- [K] [SensorKit](https://developer.apple.com/documentation/sensorkit)

#### Other authorizations
- **FinanceKit (iOS 17.4, Apple Card/Cash/Savings data).** `FinanceStore.shared.authorizationStatus()` and `requestAuthorization()`, with cases `notDetermined`, `denied`, `authorized`. Needs `NSFinancialDataUsageDescription` and the entitlement. Wallet passes (PassKit) need no permission. — [K]
- **Screen Time (FamilyControls, iOS 16).** `AuthorizationCenter.shared.authorizationStatus` (`notDetermined`, `denied`, `approved`) and `requestAuthorization(for: .individual/.child)`. — [K]
- **AlarmKit (iOS 26).** `AlarmManager.shared.authorizationState` (`notDetermined`, `denied`, `authorized`).
  - Request with `try await requestAuthorization()`; AlarmKit also auto-requests on the first alarm. Changes arrive through the `authorizationUpdates` async stream.
  - Needs `NSAlarmKitUsageDescription`. If the key is missing or empty, alarms can't be scheduled (no crash reported).
  - An iOS 26 beta bug made `authorizationState` always read `notDetermined`.
  - [V] [WWDC25 session 230](https://developer.apple.com/videos/play/wwdc2025/230/); [AlarmKit sample](https://developer.apple.com/documentation/alarmkit/scheduling-an-alarm-with-alarmkit); [forum 792819](https://developer.apple.com/forums/thread/792819)
- **Declared Age Range (iOS 26, extended in iOS 26.2 for the Texas law).** Apps request an age *range*; parents choose always, per request or never. This is a consent flow, not a TCC permission. — [V] [Apple What's new in iOS 26](https://developer.apple.com/ios/whats-new); [MacRumors iOS 26.2](https://www.macrumors.com/2025/11/04/ios-26-2-texas-age-verification-law/)
- **Paste (iOS 16).**
  - Programmatic `UIPasteboard` reads show an "Allow Paste" alert.
  - Settings has a per-app "Paste from Other Apps" choice (Ask / Deny / Allow).
  - There is no status API. `UIPasteControl` avoids the prompt.
  - [K]
- **Wi-Fi SSID.** `NEHotspotNetwork.fetchCurrent` piggybacks on Location authorization (or VPN/NEHotspot configuration). — [K]
- **Live Activities.** `ActivityAuthorizationInfo().areActivitiesEnabled` is a user toggle with no prompt. — [K]

### Inferences
- **Status models are not uniform.** For a generic library, each iOS permission needs its own adapter.
  - Six permissions have no `restricted` case: AVAudioApplication mic, Notifications, AlarmKit, SensorKit, FinanceKit and Screen Time.
  - Two have no readable state at all: Local Network and Nearby Interaction. Face ID has no permission status, only `canEvaluatePolicy`.
  - One is write-only-readable: HealthKit.
- **Request style varies.** Request-by-side-effect permissions (Bluetooth, Motion, HomeKit, Local Network, Nearby Interaction) mean the library's `request()` must perform a harmless trigger operation and observe a delegate or callback for the result.
  - Location (no completion; delegate) and Bluetooth (state callback) need delegate-to-coroutine bridging. Creating CLLocationManager and CBCentralManager on the main thread is the safest default.
- **Missing-key behavior differs.** It is mostly a crash (TCC abort) but silent for Location, Local Network (generic text), AlarmKit (cannot schedule) and Notifications (no key needed). A library should validate `Bundle.main.object(forInfoDictionaryKey:)` before requesting and return an error instead of crashing.

### Gaps
- Exact per-case "introduced in" versions came from prior knowledge. The Apple doc JSON fetched this session gives only enum-level availability (CNAuthorizationStatus iOS 9+, EKAuthorizationStatus iOS 6+); per-case `API_AVAILABLE` must be read from the SDK headers.
- Missing-key behavior for the iOS 17 EventKit keys and for Local Network on iOS 18+ is not verified.
- Provisional-Always status value is not verified.
- CLServiceSession diagnostic flag names are not verified (doc 404).
- Whether iOS 26 `SpeechTranscriber` needs authorization is not verified.
- I found no other confirmed new per-app TCC permission in iOS 26 besides AlarmKit (plus the Declared Age Range consent).

---

## 2. Mapping to a generic NotDetermined / Granted / Denied / Restricted / Limited model

### Takeaway
Most enums map cleanly. The exceptions need extra states or "unknown" handling:
- HealthKit read access
- Local Network and Nearby Interaction (no status)
- Face ID (no status; availability only)
- Notifications `provisional`/`ephemeral`
- Location `authorizedWhenInUse` vs Always, and reduced accuracy
- EventKit `writeOnly`

### Cited Findings
- Contacts: `limited` maps to Limited. — [V] [CNAuthorizationStatus](https://developer.apple.com/documentation/contacts/cnauthorizationstatus)
- EventKit: `writeOnly` maps to Limited, or to a "Granted (write)" level. `fullAccess` maps to Granted. The deprecated `authorized` aliases `fullAccess`. — [V] [EKAuthorizationStatus](https://developer.apple.com/documentation/eventkit/ekauthorizationstatus)
- ATT: the 27.2 "Additional Information" tap returns `notDetermined`, so NotDetermined can come back after a request. EU users can be re-prompted yearly. — [V] [blakecrosley](https://blakecrosley.com/blog/eu-tracking-prompt-ios-27-2)
- HealthKit: full and denied read access are indistinguishable by design, so read status is permanently unknown. — [V] search summary of [Apple doc earliestAuthorizedSampleDate](https://developer.apple.com/documentation/healthkit/hkhealthstore/earliestauthorizedsampledate(for:))
- Suggested mapping table (my synthesis from section 1):

| Permission | NotDetermined | Granted | Denied | Restricted | Limited / partial |
|---|---|---|---|---|---|
| Camera | notDetermined | authorized | denied | restricted | — |
| Microphone (AVAudioApplication) | undetermined | granted | denied | (use AVCaptureDevice .audio for restricted) | — |
| Photos readWrite | notDetermined | authorized | denied | restricted | limited (iOS 14) |
| Photos addOnly | notDetermined | authorized | denied | restricted | — |
| Location | notDetermined | authorizedAlways / authorizedWhenInUse (level) | denied (also when Location Services is off globally: check `CLLocationManager.locationServicesEnabled()`) | restricted | WhenInUse vs Always; reducedAccuracy |
| Notifications | notDetermined | authorized | denied | — | provisional (iOS 12), ephemeral (App Clip, iOS 14) |
| Contacts | notDetermined | authorized | denied | restricted | limited (iOS 18) |
| Calendar | notDetermined | fullAccess | denied | restricted | writeOnly (iOS 17) |
| Reminders | notDetermined | fullAccess | denied | restricted | — |
| Bluetooth | notDetermined | allowedAlways | denied | restricted | (AccessorySetupKit per accessory) |
| Motion | notDetermined | authorized | denied | restricted | — |
| Speech / Media / Siri / Focus | notDetermined | authorized | denied | restricted | — |
| HealthKit write | notDetermined | sharingAuthorized | sharingDenied | — | per type |
| HealthKit read | **unknowable** (only `getRequestStatusForAuthorization` gives shouldRequest/unnecessary) | | | | limited history (iOS 27) |
| ATT | notDetermined | authorized | denied | restricted | — |
| HomeKit (OptionSet) | !determined | determined+authorized | determined & !authorized | restricted | — |
| AlarmKit | notDetermined | authorized | denied | — | — |
| Local Network, Nearby Interaction | **no readable state** (infer from operation errors) | | | | |
| Face ID | no status; `canEvaluatePolicy` + `LAError.biometryNotAvailable` | | | | |

### Inferences
- The generic model needs:
  - an `Unknown/NotReadable` state (Local Network, NI, HealthKit read),
  - a "granted level/scope" dimension (Location Always vs WhenInUse; Calendar write vs full; accuracy),
  - a `Provisional` flavor for notifications. Treat provisional as Granted-but-quiet and map it to Limited.
- **Denied vs. Restricted.** Both are "cannot prompt". Only Denied is user-fixable in Settings; Restricted (Screen Time or MDM) is not.

### Gaps
- None beyond section 1.

---

## 3. Settings deep links and App Store rules

### Takeaway
The only public links are:
- `UIApplication.openSettingsURLString`, which opens the app's own Settings page and lists all its privacy toggles.
- `UIApplication.openNotificationSettingsURLString`, which opens the app's notification settings: Swift iOS 16; ObjC constant `UIApplicationOpenNotificationSettingsURLString` iOS 15.4.

There is no public per-permission deep link. `App-Prefs:`/`prefs:root=` URLs are private API and risk App Store rejection.

### Cited Findings
- `openSettingsURLString` dates from iOS 8. It opens the app's page in Settings, which contains the privacy switches for every permission the app has requested. — [K] [UIApplication.openSettingsURLString](https://developer.apple.com/documentation/uikit/uiapplication/opensettingsurlstring)
- `openNotificationSettingsURLString` is Swift iOS 16.0; the ObjC `UIApplicationOpenNotificationSettingsURLString` is iOS 15.4. — [K] [openNotificationSettingsURLString](https://developer.apple.com/documentation/uikit/uiapplication/opennotificationsettingsurlstring). UNCERTAIN on the 15.4/16.0 split; verify in the SDK header.
- An in-app notification settings screen can be linked from the system: request `.providesAppNotificationSettings` and implement `userNotificationCenter(_:openSettingsFor:)` (iOS 12). — [K]
- `openDefaultApplicationsSettingsURLString` (iOS 18.3) opens the default-apps page. It is not a permission page. — [K]
- **App Store rules.** Guideline 2.5.1 says apps may use only public APIs. `App-Prefs:root=Privacy&path=…` style URLs are non-public, and apps have been rejected for them. Guideline 5.1.1 requires a clear purpose string and forbids forcing consent or redirecting users to Settings to coerce a grant. — [K] [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- `canOpenURL:` is deprecated in iOS 27.0 (`ios(3.0, 27.0)`). — [V] [iOS 27 release notes summary](https://blakecrosley.com/blog/ios-27-release-notes). This is relevant only if the library probes URL schemes; use `open(_:)` directly.

### Inferences
- The library's `openSettings()` should use `openSettingsURLString`, except for notifications, which should prefer `openNotificationSettingsURLString` on iOS 16+. The project targets iOS 18.2+, so the Swift constant is always available.

### Gaps
- I found no public deep link to a specific privacy toggle as of iOS 27.
- I did not confirm whether iOS 26/27 changed where `openSettingsURLString` lands for apps without a Settings bundle.

---

## 4. What happens when the user changes a permission in Settings while the app runs; change callbacks

### Takeaway
When a privacy permission changes in Settings, SpringBoard SIGKILLs the app if it is suspended in the background. This is documented by developers for Contacts, Calendars, Reminders, Camera, Microphone and Photos. It is "not a crash", so the app must restore state on relaunch. Location and Notification changes are generally delivered live instead (delegate or re-read on foreground).

### Cited Findings
- "Whenever privacy settings on your app are changed in Settings.app, Springboard will restart the app via SIGKILL." Categories cited: Address Book/Contacts, Calendars, Reminders, Camera, Microphone, Photos ("and possibly some others"). The behavior is traced back to a WWDC 2012 privacy session. — [V] [Apple forum 64740](https://developer.apple.com/forums/thread/64740); [Apple forum 19433](https://developer.apple.com/forums/thread/19433); [SO archive: iOS 7 calendar privacy crash](https://kiwix.lema.org/stackoverflow_com_en_all_2023-11/questions/20075106/ios-7-app-crashes-when-changing-calendar-privacy); [SO archive: terminated due to signal 9 on allowing permission](https://kiwix.lema.org/stackoverflow_com_en_all_2023-11/questions/53493618/ios-terminated-due-to-signal-9-on-allowing-permission)
- Granting Motion & Fitness on watchOS SIGKILLs the foreground iOS companion app (2026 report). — [V] [Apple forum 827112](https://developer.apple.com/forums/thread/827112) (title only)
- **Change callbacks** (all [K]):
  - Location: `locationManagerDidChangeAuthorization(_:)` (iOS 14), also delivered on manager creation.
  - Bluetooth: `centralManagerDidUpdateState(_:)` / `peripheralManagerDidUpdateState(_:)`.
  - HomeKit: `homeManager(_:didUpdate:)`.
  - Photos: `PHPhotoLibraryChangeObserver.photoLibraryDidChange(_:)` (fires when the limited selection changes) and `PHPhotoLibraryAvailabilityObserver` (iOS 13).
  - Contacts: `CNContactStoreDidChange` notification.
  - EventKit: `EKEventStoreChanged`.
  - AlarmKit: `authorizationUpdates` async sequence ([V] [forum 792819](https://developer.apple.com/forums/thread/792819)).
  - Location iOS 18: `CLServiceSession.diagnostics` / `CLLocationUpdate` diagnostic stream.
  - Notifications, Camera, Mic, ATT, Speech, Motion and others have no callback. Re-read status on `UIApplication.willEnterForegroundNotification` / `didBecomeActiveNotification` (or the SwiftUI `scenePhase`).
- **iOS 27 MDM.** On supervised devices, MDM can pre-set privacy defaults and the system shows one consolidated prompt on first launch. "Not Now" falls back to the normal per-access prompts. — [V] [WWDC26 "What's new in managing Apple devices" transcript](https://developer.apple.com/videos/play/wwdc2026/206/)

### Inferences
- A KMP library should expose status as a cold read plus a "refresh on foreground" flow. It should not assume it will observe revocation of Camera/Mic/Photos/Contacts/Calendar live, because the process is usually killed. A grant done in Settings while the app is suspended likewise relaunches the app fresh.
- **Location toggles.** Changing Location (and Notification) toggles does not, to my knowledge, kill the app. The delegate fires on return. UNCERTAIN: no primary source found this session confirming that Location is exempt.

### Gaps
- No Apple primary documentation of the SIGKILL-on-privacy-change rule was found. The sources are developer forums and Stack Overflow from the iOS 6 to 10 era, plus a 2026 forum title. Whether it still applies identically on iOS 18 to 27 for each category, and specifically for Bluetooth, Motion, Local Network and Location, is unverified.

---

## 5. New or changed in iOS 26 and iOS 27 (as of December 2026)

### Takeaway
- **iOS 26** added one new per-app authorization, **AlarmKit** (`NSAlarmKitUsageDescription`), plus the Declared Age Range consent flow. No changes to the existing permission enums were found.
- **iOS 27** (shipped 2026-09-14) changed:
  - **HealthKit:** limited vs full history, with `earliestAuthorizedSampleDate(for:)`.
  - **ATT, 27.2:** EU expanded prompt via `preferExpandedInterface`, yearly EU re-prompt, `NSUserTrackingMarkdownUsageDescription`.
  - **Managed devices:** an MDM consolidated privacy consent prompt, which does not affect consumer apps' APIs.

### Cited Findings
- AlarmKit authorization (iOS 26): see section 1. — [V] [WWDC25 session 230](https://developer.apple.com/videos/play/wwdc2025/230/)
- Declared Age Range API (iOS 26), extended in 26.2 for Texas parental consent. — [V] [Apple What's new iOS 26](https://developer.apple.com/ios/whats-new); [MacRumors](https://www.macrumors.com/2025/11/04/ios-26-2-texas-age-verification-law/)
- **iOS/iPadOS/macOS 27: consolidated privacy consent prompt.**
  - It is shown on an app's first launch (or a website's first Safari visit) and contains the organization name, an admin justification, and "the app's own justification for each one" of the recommended components.
  - "Allow" applies the defaults with no further prompts. "Not Now" gives normal per-access prompts "just like the unmanaged state".
  - It is configured through the new declarative `app.settings` `Privacy` key. The legacy `com.apple.TCC.configuration-profile-policy` keys are deprecated.
  - The components listed by secondary sources are Accessibility, Bluetooth, Camera, Dictation, LocalNetwork, Location, LocationAccuracy and Microphone.
  - It applies to supervised devices.
  - [V] [WWDC26 session 206](https://developer.apple.com/videos/play/wwdc2026/206/); [Fleet](https://fleetdm.com/articles/wwdc-2026-what-it-admins-need-to-know); [Jamf](https://www.jamf.com/blog/wwdc26-key-takeaways-for-apple-admins/)
- HealthKit limited history (iOS 27.0) and `earliestAuthorizedSampleDate(for:)`. — [V] [release notes summary](https://blakecrosley.com/blog/ios-27-release-notes); [Apple forum 842499](https://developer.apple.com/forums/thread/842499)
- ATT expanded prompt (iOS 27.2): `requestTrackingAuthorization(preferExpandedInterface:additionalInformationAction:completionHandler:)`. — [V] [Apple doc JSON](https://developer.apple.com/documentation/apptrackingtransparency/attrackingmanager); [blakecrosley](https://blakecrosley.com/blog/eu-tracking-prompt-ios-27-2)
- iOS 27.3 beta 2 requires URL-filter apps to declare service URLs statically under `NSPIRConfiguration` in Info.plist. This is network filtering, not a user permission. — [V] search summary of [ideaxecution 27.3 beta 2](https://www.ideaxecution.com/ios-27-3-beta-2-what-changed-for-developers/) (third-party, not opened)
- A Medium post speculates about new Siri-AI mic/camera prompts in iOS 27. Treat this as speculation; it is not confirmed. — [V] [Medium](https://medium.com/@adarsh.ranjan/ios-27-what-every-ios-developer-needs-to-know-e28ae44640fe)
- **iOS 18 recap** (relevant to the iOS 18.2+ deployment target), all [K]:
  - Contacts `limited` + `ContactAccessButton`/`contactAccessPicker`
  - AccessorySetupKit
  - `CLServiceSession` + `NSLocationRequireExplicitServiceSession`
  - the Photos two-step first prompt
- **iOS 17 recap**, all [K]:
  - EventKit `fullAccess`/`writeOnly` + new keys
  - `AVAudioApplication` record permission
  - `CLLocationUpdate`/`CLMonitor`
  - HealthKit per-object authorization

### Inferences
- **Library scope for iOS 18.2+.** A permission library targeting iOS 18.2+ can drop all pre-iOS 14 APIs (legacy Photos and Location class methods) and the pre-17 EventKit/AVAudioSession paths. It must still handle `@unknown default` because new cases keep appearing (Contacts `limited` in 18).
- **Additions for iOS 27.** It should add HealthKit-limited-history awareness and an ATT EU path.

### Gaps
- I did not obtain Apple's own iOS 26 and 27 SDK release notes; the iOS 27 items come from a third-party digest quoting them.
- No authoritative list of every new Info.plist privacy key in iOS 26/27 was found.
- The consolidated-prompt component list comes from third-party admin blogs, and Apple's support page (fetched) was only a TOC.
