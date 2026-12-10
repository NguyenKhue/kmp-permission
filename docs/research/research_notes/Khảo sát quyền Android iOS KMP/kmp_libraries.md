# KMP runtime-permission libraries and cross-ecosystem references (as of 2026-12-10)

Method note: repo metadata (stars, push dates, releases, licenses, issues) was pulled live with the GitHub API (`gh`) on 2026-12-10; source code quoted below was read from each repo's default branch the same day. Star counts are snapshots. `blob/HEAD` links point at the default branch.

## Q1. Which KMP (Android + iOS) permission libraries exist, and how is each built?

### Takeaway
Only two KMP permission libraries have real adoption: moko-permissions (661 stars; no release since 0.20.1 in Aug 2025) and Calf's `calf-permissions` (part of Calf, 1,761 stars for the whole repo, active). Grant (brewkits, 115 stars, 3.0.0 in Nov 2026) is the most feature-complete newcomer. Several 2026 micro-libraries (KMPermission, Aagya, PermPilot, Sentinel) already have the richer status model this project wants, but almost nobody uses them. No official JetBrains or Google KMP permission library was found.

### Cited Findings

#### Inventory with one-line verdicts (metadata from GitHub API, 2026-12-10)
| Library | Repo | Stars | Last release | License | Verdict |
|---|---|---|---|---|---|
| moko-permissions | [icerockdev/moko-permissions](https://github.com/icerockdev/moko-permissions) | 661 | release/0.20.1, 2025-08-28 (last push 2025-08-28) | Apache-2.0 | De-facto standard and the only KMP entry in kmp-awesome before Grant. It has been dormant for 16 months with 42 open issues. Suspend + exception API. |
| Calf (calf-permissions) | [MohamedRejeb/Calf](https://github.com/MohamedRejeb/Calf) | 1,761 (whole Calf repo) | v0.14.0, 2026-09-13 | Apache-2.0 | Active. A port of Accompanist's Compose-state API to KMP. Compose-only, `@ExperimentalPermissionsApi`. |
| Grant | [brewkits/Grant](https://github.com/brewkits/Grant) | 115 | v3.0.0, 2026-11-15 | Apache-2.0 | Newest serious contender. Headless Activity, process-death handling, fakes, PARTIAL_GRANTED. Heavy and opinionated (Koin module, dialogs). |
| KMPermission | [Ahmadhussain0335/KMPermission](https://github.com/Ahmadhussain0335/KMPermission) | 2 | v0.3.0, 2026-10-23 (repo created 2026-10-22) | Apache-2.0 | Closest design to a "core + compose" split with a 6-state model. Brand new, no adoption. |
| Aagya | [ksharma-xyz/aagya](https://github.com/ksharma-xyz/aagya) | 1 | v0.3.0, 2026-08-13 | Apache-2.0 | Well-reasoned state machine (`Denied(canAskAgain)`), "bring your own storage". Tiny. |
| PermPilot | [AlirezaJavan/PermPilot](https://github.com/AlirezaJavan/PermPilot) | 3 | v1.2.0, 2026-07-14 | Apache-2.0 | Richest status model (`Limited(reason)`, `ConfigurationError(reason)`), StateFlow per permission, ships a `FakePermissionController`. Tiny. |
| Sentinel | [sitharaj88/sentinel-kmp](https://github.com/sitharaj88/sentinel-kmp) | 0 | v1.0.0, 2026-01-02 | Apache-2.0 | Single release, no activity since. Sealed status with `PermanentlyDenied`. |
| kPermissions (the-best-is-best) | [the-best-is-best/kPermissions](https://github.com/the-best-is-best/kPermissions) | 2 | no GitHub releases; klibs lists 3.0.0 (Mar 2026) | none declared on GitHub | Modular expect/actual plus optional Compose. No license file, so risky to depend on. |
| Kmm-Permissions (Maven `tech.kotlinlang:permission`) | [reyazoct/Kmm-Permissions](https://github.com/reyazoct/Kmm-Permissions) | 14 | v0.15.0, 2025-10-05 | MIT | Four permissions (Location, Notification, Camera, RecordAudio), each with its own result type. Bundled with camera/pdf/geocoder helpers. A utility kit rather than a permission library. |
| compose-permissionx | [eygraber/compose-permissionx](https://github.com/eygraber/compose-permissionx) | 63 | 0.3.0, 2026-02-16 | MIT | **Android-only.** Built on Accompanist to fix its preview crash, initial state and permanently-denied detection. |
| KmpPermissions (TheArchitect123) | [TheArchitect123/KmpPermissions](https://github.com/TheArchitect123/KmpPermissions) | 1 | none (last push 2024-05-12) | MIT | Empty README. Abandoned. |
| heimdall | [Pliniodev/heimdall](https://github.com/Pliniodev/heimdall) | 0 | none (2024-08-09) | MIT | README says "WIP". Abandoned. |
| permissions-lib-kmp | [connecttag/permissions-lib-kmp](https://github.com/connecttag/permissions-lib-kmp) | 0 | JitPack 1.0.0 (pushed 2026-10-06) | none | Arabic-language README, JitPack only. Not relevant. |
| KRelay | [brewkits/KRelay](https://github.com/brewkits/KRelay) | 14 | (pushed 2026-10-01) | Apache-2.0 | Not a permission library: it is an event bridge that dispatches UI commands (including permission requests) from a ViewModel. |
| Demo/sample repos | e.g. [rishabhsingh2002/KMP-Permissions](https://github.com/rishabhsingh2002/KMP-Permissions), NORMss/PermissionHandlingKMP, sundar2627/KMP-PermissionHandling, MuroSar/KMP-PermissionHandling, swagatmali/PermissionHandlingKMP, thiago-solfo/PermissionKMP, MileneEmmel/PermissionKMP, jetpack-compose-multiplatform/PermissionsKMP, oussama-dz/ComposeMultiplatformPermissions | 0–2 | — | — | Tutorials and samples, not libraries. |
| Other Maven Central hits | `network.chaintech:cmp-easy-permission`, `com.coderwise.libs:permissions`, `io.github.popradiarpad:ensure-camera-permission` ([search results](https://central.sonatype.com/artifact/network.chaintech/cmp-easy-permission)) | ? | ? | ? | Found only as artifacts; the GitHub source could not be located (`Chaintech-Network/cmp-easy-permission` returns 404). Not evaluated. |

- kmp-awesome (terrakok, 5.9k stars) lists exactly two permission libraries, MOKO Permissions and Grant — [kmp-awesome README](https://github.com/terrakok/kmp-awesome)
- A web search surfaced PermPilot, the-best-is-best kpermissions-core, `tech.kotlinlang:permission`, Grant and moko on klibs.io / Maven Central, but no JetBrains- or Google-authored KMP permission library — [klibs PermPilot](https://klibs.io/project/AlirezaJavan/PermPilot), [klibs kpermissions-core](https://klibs.io/package/io.github.the-best-is-best/kpermissions-core), [Sonatype tech.kotlinlang:permission](https://central.sonatype.com/artifact/tech.kotlinlang/permission), [klibs Kmm-Permissions](https://klibs.io/project/reyazoct/Kmm-Permissions)
- `fondesa/kpermissions` (520 stars, last release 3.5.0 on 2024-02-22) is **Android-only** despite the name, so it is not KMP — [fondesa/kpermissions](https://github.com/fondesa/kpermissions)

#### moko-permissions (icerockdev) — detailed
- **Modules / permission list (0.20.1):** `permissions` (core), `permissions-compose`, `permissions-test`, plus per-permission modules. `-bluetooth` provides BLUETOOTH_LE, BLUETOOTH_SCAN, BLUETOOTH_CONNECT and BLUETOOTH_ADVERTISE. `-camera` provides CAMERA, `-contacts` CONTACTS (read and write split in 0.20.0), `-gallery` GALLERY, and `-location` LOCATION, COARSE_LOCATION and BACKGROUND_LOCATION. `-microphone` provides RECORD_AUDIO, `-motion` MOTION, `-notifications` REMOTE_NOTIFICATION, and `-storage` STORAGE and WRITE_STORAGE. There is also an `-avfoundation` helper — [README](https://github.com/icerockdev/moko-permissions/blob/HEAD/README.md)
- **Module split history:** 0.19.0 (2025-02-08) "split library to multiple modules with specific permissions to solve AppStore warnings" (#11, #103, #142). Before that, linking every iOS framework triggered App Store rejections for missing purpose strings. Issue #103 ("AppStore connect rejects due to undescribed permissions") was the most-commented issue in the repo (11 comments) — [release 0.19.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.19.0), [issue #103](https://github.com/icerockdev/moko-permissions/issues/103)
- **Public API:**
  - `expect interface PermissionsController { suspend fun providePermission(permission: Permission); suspend fun isPermissionGranted(...): Boolean; suspend fun getPermissionState(...): PermissionState; fun openAppSettings() }`
  - Denial is signalled by exceptions: `DeniedException`, `DeniedAlwaysException : DeniedException`, and `RequestCanceledException`.
  - `Permission` is an interface carrying an `expect interface PermissionDelegate`; each module contributes extensions such as `val Permission.Companion.LOCATION`.
  - Sources: [PermissionsController.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions/src/commonMain/kotlin/dev/icerock/moko/permissions/PermissionsController.kt), [DeniedExceptions.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions/src/commonMain/kotlin/dev/icerock/moko/permissions/DeniedExceptions.kt), [LocationPermission.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/commonMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.kt)
- **Status model:** `enum PermissionState { NotDetermined, NotGranted, Granted, Denied, DeniedAlways }`. `NotGranted` was added in 0.18.0 for Android only (#105) — [PermissionState.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions/src/commonMain/kotlin/dev/icerock/moko/permissions/PermissionState.kt), [release 0.18.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.18.0)
- **Obtaining the Activity on Android:**
  - `PermissionsControllerImpl(applicationContext)` needs `bind(activity: ComponentActivity)` to be called. Bind registers a `RequestMultiplePermissions` launcher directly on `activity.activityResultRegistry`, using a UUID key, and observes `ON_DESTROY` to unregister.
  - If bind was never called, `providePermission` waits **2000 ms** for a launcher, then throws "`bind` function was never called".
  - Requests are serialized with a `Mutex`, and results travel through a `MutableSharedFlow(extraBufferCapacity = 1)`.
  - 0.18.0 replaced the old Fragment-based approach ("request permissions without fragmentManager", #114). Before that, a `ClassCastException ... cannot be cast to FragmentActivity` was common (#106).
  - Sources: [PermissionsControllerImpl.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions/src/androidMain/kotlin/dev/icerock/moko/permissions/PermissionsControllerImpl.kt), [issue #106](https://github.com/icerockdev/moko-permissions/issues/106)
- **"Denied permanently" detection on Android:**
  - After a request, the result is DENIED if `shouldShowRequestPermissionRationale(activity, permissions.keys.first())` is true, otherwise DENIED_ALWAYS. Only the *first* key is checked, and an empty result map is treated as CANCELLED.
  - `getPermissionState()` never returns `DeniedAlways` or `NotDetermined` for normal runtime permissions on Android. It returns `Granted`, `Denied` (when every permission has rationale = true) or `NotGranted`, because a status check cannot tell "never asked" from "permanently denied".
  - Notifications below API 33 use `NotificationManagerCompat.areNotificationsEnabled()`, mapping to `Granted` or `DeniedAlways`.
  - Sources: [PermissionsControllerImpl.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions/src/androidMain/kotlin/dev/icerock/moko/permissions/PermissionsControllerImpl.kt), [NotificationPermission.android.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-notifications/src/androidMain/kotlin/dev/icerock/moko/permissions/notifications/NotificationPermission.android.kt)
- **Location on Android:** LOCATION requests FINE+COARSE on API 31+ and FINE only below that. COARSE_LOCATION requests COARSE only. BACKGROUND_LOCATION requests FINE+COARSE+BACKGROUND together on 31+ (FINE+BACKGROUND on Q). Android 11+ actually requires the background permission to be requested separately, after foreground access is granted. Approximate-only grants are not modeled: open issue #191 (2026-04-15) reports "Approximate location is treated as denied for ACCESS_FINE_LOCATION" — [LocationPermission.android.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/androidMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.android.kt), [issue #191](https://github.com/icerockdev/moko-permissions/issues/191)
- **iOS:**
  - `PermissionsController` (iOS) delegates to per-permission `PermissionDelegate { suspend fun providePermission(); suspend fun getPermissionState() }`, and `openAppSettings()` opens `UIApplicationOpenSettingsURLString`.
  - Location uses a **file-level singleton** `LocationManagerDelegate : NSObject, CLLocationManagerDelegateProtocol`. It owns a `CLLocationManager` and one nullable callback; `locationManagerDidChangeAuthorization` resumes a `suspendCoroutine`.
  - Status mapping: `Denied` and `Restricted` map to `DeniedAlways`. `WhenInUse` maps to `Granted`, except for BACKGROUND_LOCATION, where it maps to `NotGranted`.
  - Fixes landed in 0.20.0 for "ios suspend on location request" (#177) and "ios crash on deny remote notification" (#141), and the location code was migrated off the deprecated API (#148).
  - Sources: [LocationManagerDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationManagerDelegate.kt), [LocationPermission.ios.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.ios.kt), [release 0.20.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.20.0)
- **Compose:** `permissions-compose` provides `@Composable expect fun rememberPermissionsControllerFactory(): PermissionsControllerFactory` and `BindEffect(controller)`. On Android, BindEffect casts `LocalContext.current` to `ComponentActivity` and throws otherwise. Open issue #192 (2026-07-02): crash in `BindEffect` when `LocalContext` is a `ContextThemeWrapper` — [BindEffect.android.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-compose/src/androidMain/kotlin/dev/icerock/moko/permissions/compose/BindEffect.android.kt), [issue #192](https://github.com/icerockdev/moko-permissions/issues/192)
- **Testability:** a `permissions-test` artifact exists for commonTest — [README](https://github.com/icerockdev/moko-permissions/blob/HEAD/README.md)
- **Design weaknesses visible in issues:**
  - #154: `DeniedAlwaysException` should not extend `DeniedException`.
  - #186: avoid requiring a binding just to check state.
  - #29 and #122: no multi-permission request.
  - #132: no "limited" gallery access.
  - #138: building targets other than iOS/Android is a problem.
  - #184: `SCHEDULE_EXACT_ALARM` is not supported.
  - Issues #167 ("Is this repo still active", 2025-06) and the open-issue count show maintenance concern.
  - Source: [issues list](https://github.com/icerockdev/moko-permissions/issues)

#### Calf `calf-permissions` (MohamedRejeb) — detailed
- **Targets:** android, iOS, desktop, js, wasmJs. Desktop, js and wasmJs have actual implementations in each module, mostly stubs. Modules: `core`, `location`, `background-location`, `bluetooth`, `calendar`, `camera`, `contacts`, `gallery`, `microphone`, `notifications`, `wifi` — [repo tree](https://github.com/MohamedRejeb/Calf/tree/main/calf-permissions)
- **Permission list (from common sources):**
  - Location: FineLocation, CoarseLocation, BackgroundLocation.
  - Media: Gallery, ReadImage, ReadVideo, Camera, RecordAudio.
  - Bluetooth: BluetoothLe, BluetoothScan, BluetoothConnect, BluetoothAdvertise.
  - Calendar and contacts: Read/WriteCalendar, Read/WriteContacts.
  - Core: Notification, RemoteNotification, Storage (read/write) and SMS. Wi-Fi lives in its own module.
  - Source: [LocationPermissions.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/location/src/commonMain/kotlin/com.mohamedrejeb.calf/permissions/LocationPermissions.kt)
- **API shape (Compose-only, Accompanist clone):**
  - Entry point: `@Composable rememberPermissionState(permission, onPermissionResult: (Boolean) -> Unit): PermissionState`.
  - `PermissionState { val permission; var status: PermissionStatus; fun launchPermissionRequest(); fun openAppSettings() }`.
  - `sealed interface PermissionStatus { Granted; Denied(shouldShowRationale: Boolean) }`, all `@ExperimentalPermissionsApi`.
  - `Permission` is an `open class Permission(val name: String)`, with modules self-registering through `PermissionDelegateRegistry`.
  - In Compose preview (`LocalInspectionMode`) it returns a fake state with status Granted.
  - Sources: [PermissionState.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/commonMain/kotlin/com.mohamedrejeb.calf/permissions/PermissionState.kt), [PermissionsUtil.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/commonMain/kotlin/com.mohamedrejeb.calf/permissions/PermissionsUtil.kt)
- **Android:** `rememberLauncherForActivityResult(RequestPermission())`, so a single permission string per state. It finds the Activity with `context.findActivity()`. Status = `checkPermission ? Granted : Denied(activity.shouldShowRationale(...))`, so before the first request status is `Denied(false)`, the same value as "permanently denied" (identical to Accompanist). `PermissionLifecycleCheckerEffect` re-reads status on resume. `openAppSettings` uses `ACTION_APP_NOTIFICATION_SETTINGS` for Notification on 33+ — [MutablePermissionState.android.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/MutablePermissionState.android.kt)
- **iOS:**
  - The iOS `MutablePermissionStateImpl` gets a `PermissionHelper` from the registry. `shouldShowRationale` is **re-purposed** on iOS: `NotDetermined` maps to `Denied(false)` ("can launch") and `Denied`/`Restricted` map to `Denied(true)`. `handleLaunchPermissionRequest` only shows the system prompt when `shouldShowRationale == false`.
  - The location helper creates its own `CLLocationManager` and delegate per helper instance, uses the deprecated `CLLocationManager.authorizationStatus()` class method and the `didChangeAuthorizationStatus` delegate callback, and maps WhenInUse and Always both to Granted.
  - `openAppSettings` uses `UIApplicationOpenNotificationSettingsURLString` for notifications on iOS 16+.
  - Sources: [MutablePermissionState.ios.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/MutablePermissionState.ios.kt), [PermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/PermissionHelper.kt), [LocationPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/location/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/LocationPermissionHelper.kt)
- **Issue history showing semantic confusion:**
  - #258 "Inconsistent shouldShowRationale logic between Android and iOS".
  - #282 "[iOS] When location is not determined, shouldShowRational must be true ...".
  - #154 "How to understand whether permission is shouldShowRational or NotDetermined on iOS".
  - #284 "Permanently denied permission not working".
  - #411 "iOS Permission state not update coming back from setting" (2026-03).
  - #191 "RemoteNotification PermissionStatus is always Granted for Android".
  - #184 / #173 storage permission reported Granted when it isn't.
  - #253 "Missing purpose string in Info.plist".
  - #386 `IllegalArgumentException: Permission array contains empty string on Android 10`.
  - #248 `MultiplePermissionsState: NotImplementedError`.
  - Source: [Calf issues search "permission"](https://github.com/MohamedRejeb/Calf/issues?q=permission)
- **Releases:** v0.12.0 (2026-04-16) registers for remote notifications on iOS after the permission is granted. v0.8.0 added Android background location (API 29+) and an "ios permission show rational state" fix — [Calf releases](https://github.com/MohamedRejeb/Calf/releases)
- **Testability:** no fake or test artifact found; the only seam is the preview stub. This is my reading of the source tree, not a statement in the docs.

#### Grant (brewkits) — detailed
- **Positioning (README):** "Type-safe permission management for Kotlin Multiplatform — Android, iOS & Browser". Claims to handle "silent deadlocks, Android process death, iOS Info.plist crashes, partial media/location access, and hardware service state". Requires Android 8.0+ (API 26), iOS 13+, Kotlin 2.x — [README](https://github.com/brewkits/Grant/blob/HEAD/README.md)
- **API:**
  - `interface GrantManager { suspend fun checkStatus(grant): GrantStatus; suspend fun request(grant): GrantStatus; suspend fun request(grants: List): Map<…>; fun openSettings(); fun openSettings(grant); fun setLauncher(launcher: GrantLauncher) }`.
  - `enum GrantStatus { GRANTED, PARTIAL_GRANTED, DENIED, DENIED_ALWAYS, NOT_DETERMINED, BUSY }`.
  - `sealed interface GrantPermission`, with `enum AppGrant` (24 entries: CAMERA, GALLERY, GALLERY_IMAGES_ONLY, GALLERY_VIDEO_ONLY, GALLERY_ADD_ONLY, STORAGE, LOCATION, LOCATION_ALWAYS, NOTIFICATION, SCHEDULE_EXACT_ALARM, BLUETOOTH(+SCAN/CONNECT/ADVERTISE), MICROPHONE, CONTACTS, READ_CONTACTS, MOTION, CALENDAR, READ_CALENDAR, NEARBY_WIFI_DEVICES, LOCAL_NETWORK, APP_TRACKING, USE_FULL_SCREEN_INTENT) and an escape hatch `RawPermission(identifier, androidPermissions, iosUsageKey)`.
  - The ViewModel-level `GrantHandler` / `GrantGroupHandler` expose `StateFlow`, and an optional `GrantEventListener` reports funnel analytics.
  - Sources: [GrantManager.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/commonMain/kotlin/dev/brewkits/grant/GrantManager.kt), [GrantStatus.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/commonMain/kotlin/dev/brewkits/grant/GrantStatus.kt), [GrantType.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/commonMain/kotlin/dev/brewkits/grant/GrantType.kt), [GrantPermission.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/commonMain/kotlin/dev/brewkits/grant/GrantPermission.kt)
- **Obtaining the Activity on Android (headless transparent Activity):**
  - "Grant ships a self-contained transparent Activity, so `request()` opens the system dialog from anywhere". `setLauncher` lets the app plug in its own `ActivityResultLauncher` instead.
  - `GrantRequestActivity : ComponentActivity` registers `RequestMultiplePermissions` in `onCreate`. Its `GrantRequestViewModel` keeps `alreadyLaunched` and `requestId` in a `SavedStateHandle` so the request survives process death.
  - Sources: [README](https://github.com/brewkits/Grant/blob/HEAD/README.md), [GrantRequestActivity.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/androidMain/kotlin/dev/brewkits/grant/impl/GrantRequestActivity.kt)
- **Denied-permanently detection on Android:**
  - Combines live `shouldShowRequestPermissionRationale` (consulted first), a persisted "requested before" flag (`GrantStore`, backed by `SharedPreferencesGrantStore`, with `store.setRequested(grant)`) and the result the dialog Activity computed. If no Activity is available, it falls back to the stored status.
  - It explicitly special-cases approximate location (`isApproximateLocationGranted()` gives PARTIAL_GRANTED) and Android 14 partial media access (`READ_MEDIA_VISUAL_USER_SELECTED` gives PARTIAL_GRANTED). Code comments describe earlier bugs where the request-history fallback wrongly escalated these to DENIED_ALWAYS.
  - Source: [PlatformGrantDelegate.android.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/androidMain/kotlin/dev/brewkits/grant/impl/PlatformGrantDelegate.android.kt)
- **iOS:**
  - The iOS frameworks are isolated in opt-in modules (`grant-location`, `-gallery`, `-camera`, `-contacts`, `-calendar`, `-motion`, `-bluetooth`, `-location-always`), and each needs `GrantX.shared.initialize()` at startup. In 3.0.0, Location, Gallery and Camera moved out of core after issue #91 ("grant-core always links CoreLocation … ITMS-90683 risk").
  - Grant validates `Info.plist` keys before requesting, which "turn[s] the classic SIGABRT production crash into a clear error".
  - Sources: [README](https://github.com/brewkits/Grant/blob/HEAD/README.md), [v3.0.0 release](https://github.com/brewkits/Grant/releases/tag/v3.0.0), [issue #91](https://github.com/brewkits/Grant/issues/91)
- **Compose:** `grant-compose` provides Material 3 `GrantDialog(handler)` with rationale and settings-guide dialogs. **Testing:** `grant-testing` provides `FakeGrantManager`, `FakeServiceManager`, `MultiGrantFakeManager` and `FakeGrantStore`, which record every call. **Extras:** service-state checks (is GPS or Bluetooth on), a BOM, and desktop/browser previews — [README](https://github.com/brewkits/Grant/blob/HEAD/README.md)
- **Issue history:**
  - #55 "Permission request is swallowed on app restart on Android".
  - #41 "'Open Settings' is still not possible if permission has been denied twice".
  - #33 "PARTIAL_GRANTED prevents Grant from opening the settings dialog for LOCATION_ALWAYS".
  - #32 "Timing issue in GrantHandler.kt on requestMutex".
  - #24 and #53: the Android dialog does not open.
  - #25, #38 and #45: Apple flagged undeclared permissions because frameworks were linked anyway.
  - Source: [Grant issues](https://github.com/brewkits/Grant/issues?q=is%3Aissue)

#### Small 2026 libraries — API notes
- **KMPermission:**
  - `PermissionManager : PermissionObserver` offers `suspend request(p)`, `suspend request(vararg)`, callback overloads, `fun check(p): PermissionStatus` (non-suspend), `areGranted`, `openSettings`, and `observe(p): Flow` (re-emits on foreground).
  - `sealed interface PermissionStatus { Granted, Limited, Denied, PermanentlyDenied, Restricted, NotDetermined }`.
  - Denials are returned as statuses; exceptions (`PermissionException`) are reserved for misconfiguration, such as a missing manifest entry or Info.plist key.
  - `kmppermission-compose` has `rememberPermissionState`, `rememberMultiplePermissions`, `rememberPermissionLauncher`, `PermissionEffect` and `PermissionButton`.
  - Android API 26+, iOS 15+. The README says an XCUITest suite answers real iOS alerts.
  - Sources: [README](https://github.com/Ahmadhussain0335/KMPermission/blob/HEAD/README.md), [PermissionStatus.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/HEAD/kmppermission-core/src/commonMain/kotlin/io/github/ahmadhussain0335/kmppermission/PermissionStatus.kt), [PermissionManager.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/HEAD/kmppermission-core/src/commonMain/kotlin/io/github/ahmadhussain0335/kmppermission/PermissionManager.kt)
- **Aagya:**
  - `PermissionStatus { NotDetermined; Granted; Denied(canAskAgain: Boolean); Restricted }`.
  - A separate `PermissionResult { Granted; Denied(canAskAgain, reason: DenialReason); Cancelled; PolicyExhausted }`, where `DenialReason { UserDenied, SystemSuppressed, PresentationUnavailable, PlatformError }`.
  - "Stateless by default" (rationale and `CLAuthorizationStatus` are the source of truth). Optional `:store-datastore` and `:store-userdefaults` adapters support a stricter app policy.
  - Sources: [README](https://github.com/ksharma-xyz/aagya/blob/HEAD/README.md), [PermissionStatus.kt](https://github.com/ksharma-xyz/aagya/blob/HEAD/aagya-state/src/commonMain/kotlin/xyz/ksharma/aagya/permission/PermissionStatus.kt), [PermissionResult.kt](https://github.com/ksharma-xyz/aagya/blob/HEAD/aagya-state/src/commonMain/kotlin/xyz/ksharma/aagya/permission/PermissionResult.kt)
- **PermPilot:**
  - `PermissionController { val events: SharedFlow<PermissionEvent>; fun state(p): StateFlow<PermissionState>; suspend fun request(p: Permission.Runtime); suspend fun requestAll(vararg); fun openAppSettings(); fun openAppSettings(special: Permission.Special); fun refreshAll() }`.
  - `PermissionState { NotDetermined; Granted; Denied(canRequestAgain); PermanentlyDenied; Restricted; Limited(reason: PartialMediaAccess | SelectedContactsOnly | ApproximateLocationOnly); ConfigurationError(reason: NoHostActivity | MissingUsageDescription | MissingManifestDeclaration | HealthApiUnavailable) }`.
  - Ships `FakePermissionController` in core, plus optional `PermissionPersistence`.
  - Sources: [PermissionState.kt](https://github.com/AlirezaJavan/PermPilot/blob/HEAD/permpilot-core/src/commonMain/kotlin/io/github/alirezajavan/permpilot/PermissionState.kt), [PermissionController.kt](https://github.com/AlirezaJavan/PermPilot/blob/HEAD/permpilot-core/src/commonMain/kotlin/io/github/alirezajavan/permpilot/PermissionController.kt), [FakePermissionController.kt](https://github.com/AlirezaJavan/PermPilot/blob/HEAD/permpilot-core/src/commonMain/kotlin/io/github/alirezajavan/permpilot/FakePermissionController.kt)
- **Sentinel:** `PermissionStatus { Granted; NotDetermined; Denied(shouldShowRationale); PermanentlyDenied }`, a `rememberPermissionController()`, and "re-checks permissions on app resume". Desktop is auto-granted and the web uses `navigator.permissions` — [README](https://github.com/sitharaj88/sentinel-kmp/blob/HEAD/README.md), [PermissionStatus.kt](https://github.com/sitharaj88/sentinel-kmp/blob/HEAD/sentinel/src/commonMain/kotlin/in/sitharaj/sentinel/PermissionStatus.kt)
- **Kmm-Permissions (`tech.kotlinlang`):** `sealed class Permission<T> { Location; Notification; Camera; RecordAudio }`, with `PermissionHelper { suspend fun <T> checkIsPermissionGranted(p: Permission<T>): T; suspend fun <T> requestForPermission(p): T; fun openSettings() }` held in a global singleton `HelperHolder` — [Permission.kt](https://github.com/reyazoct/Kmm-Permissions/blob/HEAD/permission/src/commonMain/kotlin/tech/kotlinlang/permission/Permission.kt), [PermissionHelper.kt](https://github.com/reyazoct/Kmm-Permissions/blob/HEAD/permission/src/commonMain/kotlin/tech/kotlinlang/permission/PermissionHelper.kt)

### Inferences
- The two widely used libraries are each weak on the axis kmp-permission plans to split. Moko's core is Compose-free but needs an explicit Activity `bind`, reports denial through exceptions, and is now dormant. Calf is Compose-only and inherits Accompanist's ambiguous `Denied(shouldShowRationale)`. That leaves a real gap for a well-maintained "Compose-free core + Compose module" library.
- The newer libraries converge on the same design: `NotDetermined / Granted / Limited / Denied(canAskAgain) / PermanentlyDenied / Restricted` statuses, statuses instead of exceptions for user denial, Flow/StateFlow observation that refreshes on resume, a fake controller for tests, a headless Activity or launcher registry on Android, and per-framework iOS modules. This is effectively the current consensus design.
- Per-permission iOS modules are now mandatory in practice. Moko (0.19.0) and Grant (3.0.0) both had to split after App Store ITMS-90683 rejections, and Grant shows the split is easy to get wrong: core still linked CoreLocation until 3.0.0.
- Grant's headless-Activity plus SavedStateHandle approach is the only one in the KMP space that explicitly targets process death. Moko's register-on-bound-Activity approach loses the pending continuation when the process dies.

### Gaps
- klibs.io renders client-side, so its full permission search list could not be read; the inventory relies on GitHub search, kmp-awesome and web search, and may miss obscure artifacts.
- No GitHub source was found for `network.chaintech:cmp-easy-permission`, `com.coderwise.libs:permissions` or `io.github.popradiarpad:ensure-camera-permission`; their maintainers, dates and APIs are unverified.
- No evidence of an official JetBrains or Google KMP permission library was found. This is an absence of findings, not a confirmed statement from either company.
- Download or usage numbers (Maven Central stats) are not public, so adoption is inferred from GitHub stars only.
- Calf's per-module permission README table could not be extracted (docs/permissions.md showed only screenshots in the parsed portion).

## Q2. Accompanist Permissions (Android-only reference): API, status, deprecation

### Takeaway
Accompanist Permissions is still published and is not marked deprecated: its README lists it without the "Deprecated & Removed" label given to other modules, it remains `@ExperimentalPermissionsApi`, and the last release is v0.37.3 (2025-04-28). It has **not** moved into androidx. Its two-state model, `Granted | Denied(shouldShowRationale)`, is the source of the "can't tell never-asked from permanently-denied" ambiguity that Calf copied.

### Cited Findings
- **API:** `sealed interface PermissionStatus { object Granted; data class Denied(val shouldShowRationale: Boolean) }`, with extension `isGranted` / `shouldShowRationale`, all under `@RequiresOptIn ExperimentalPermissionsApi`. `PermissionLifecycleCheckerEffect` refreshes status on `ON_RESUME` when the permission is not granted — [PermissionsUtil.kt](https://github.com/google/accompanist/blob/HEAD/permissions/src/main/java/com/google/accompanist/permissions/PermissionsUtil.kt)
- **Status:** the Accompanist README lists "Permissions: A library that provides Android runtime permissions support for Jetpack Compose" with no deprecation label, while Navigation-Animation, Navigation-Material and System UI Controller are marked "(Deprecated & Removed)". The latest release is v0.37.3 (2025-04-28) and the last repo push was 2025-08-18 — [Accompanist README](https://github.com/google/accompanist), [releases](https://github.com/google/accompanist/releases)
- **Accompanist policy:** "The goal of these libraries is to upstream them into the official toolkit, at which point they will be deprecated and removed from Accompanist" — [Accompanist README](https://github.com/google/accompanist)
- Google's August 2023 update said the team was still evaluating how to handle permissions and Compose at the platform level, and was fine leaving the solution in Accompanist meanwhile — [Android Developers blog, Aug 2023](https://medium.com/androiddevelopers/an-update-on-jetpack-compose-accompanist-libraries-august-2023-ac4cbbf059f1)
- A 2024 Kotlin Slack thread asked whether permissions would move out of Accompanist; no answer was visible — [kotlinlang Slack](https://slack-chats.kotlinlang.org/t/23111192/does-anybody-know-if-there-are-plans-to-migrate-the-accompan)
- A third-party DEV post claims new projects should use official `ActivityResultContracts` instead. This is not an official Google source — [DEV Community](https://dev.to/myougatheaxo/accompanist-migration-guide-official-api-alternativespermissionssystemuicontroller-77o)
- **Most-discussed Accompanist permission issues:**
  - #1207 "'Ask every time' doesn't trigger a state change" (13 comments).
  - #1363 "Support an API to handle the 'need settings' for permission" (13).
  - #1498 "Preview breaks for composables using permissions: no activity context" (11).
  - #1740 "onPermissionsResult isn't triggered on POST_NOTIFICATIONS (API 33)".
  - #1781 "`MutableMultiplePermissionsState.shouldShowRationale` returns true despite some permissions being Denied(false)".
  - #1721 and #1690 "Pass PermissionStatus instead of boolean to onPermissionResult".
  - #1542 "Special permissions support".
  - Source: [accompanist issues](https://github.com/google/accompanist/issues?q=permission)
- compose-permissionx (eygraber, 63 stars, 0.3.0 on 2026-02-16) exists to fix three things Accompanist "won't (or can't) solve": the preview crash, "the default state of the permission before a request is made", and "detecting whether a permission was permanently denied". It cites Accompanist issues #1066 and #1300 and PR #990 as evidence that Google won't change this — [compose-permissionx README](https://github.com/eygraber/compose-permissionx)

### Inferences
- Accompanist is effectively in maintenance mode (no release in about 19 months as of Dec 2026) but is not formally deprecated, and androidx has no Compose permission API. A new KMP library cannot count on an upstream Compose permission primitive and must build on `ActivityResultRegistry` / `rememberLauncherForActivityResult` directly.
- The Accompanist issue list is effectively a requirements list for a Compose module: a result callback carrying the status, a "needs settings" state, a working preview, and multi-permission rationale semantics.

### Gaps
- No official 2026 statement on Accompanist Permissions' future was found; the "not deprecated" conclusion comes from the README and release history only.

## Q3. Other ecosystems as design references (Flutter, React Native, Expo)

### Takeaway
Flutter `permission_handler` 13.1.1 has the richest enum: `denied, granted, restricted, limited, permanentlyDenied, provisional`. react-native-permissions 5.7.1 has the cleanest decision tree, `UNAVAILABLE / DENIED / BLOCKED / GRANTED / LIMITED`, plus dedicated notification and location-accuracy APIs. Expo uses `status` + `granted` + `canAskAgain` + `expires`, with per-module extras. All three admit that on Android a plain *check* cannot return "permanently denied". Only a request reveals it, unless the library persists a "was asked" flag (Expo does).

### Cited Findings

#### Flutter `permission_handler` (Baseflow)
- **Metadata:** 2,173 stars, MIT, 155 open issues, last push 2026-12-08. The latest pub.dev version is 13.1.1, published 2026-12-07; it requires Dart 3.12 / Flutter 3.44 and uses federated packages `_android 14.2.1`, `_apple 9.7.0`, `_html 0.1.5`, `_windows 0.2.6` and `_platform_interface 4.5.0` — [repo](https://github.com/Baseflow/flutter-permission-handler), [pub.dev API](https://pub.dev/packages/permission_handler), [CHANGELOG](https://github.com/Baseflow/flutter-permission-handler/blob/HEAD/permission_handler/CHANGELOG.md)
- **Status enum:** `denied` ("permission needs to be asked first"), `granted`, `restricted` (iOS only: "the OS denied access … such as parental controls"), `limited` (iOS 14+ and Android 14+, photo library), `permanentlyDenied`, and `provisional` (iOS 12+ notifications) — [permission_status.dart](https://github.com/Baseflow/flutter-permission-handler/blob/HEAD/permission_handler_platform_interface/lib/src/permission_status.dart)
- **Documented Android limitation (quoted from the source doc comment):** permanentlyDenied is "Only returned as the result of a request, never by a status check. Android offers no API to tell a permanently denied permission apart from one that was never requested or that the user reset to 'Ask every time' … so `status` reports `denied` for all of them". On Android 11+ it means "the user denied the permission for a second time"; on iOS it means "the user has denied access" — [permission_status.dart](https://github.com/Baseflow/flutter-permission-handler/blob/HEAD/permission_handler_platform_interface/lib/src/permission_status.dart)
- **Android detection mechanism:** `PermissionManager` captures `shouldShowRequestPermissionRationale` for every permission *before* the request (`shouldShowRationaleBeforeRequest`). `PermissionUtils.toPermissionStatus` compares it with the value after the result "to detect a permission that just became permanently denied". The activity is attached through `setActivity` (Flutter plugin ActivityAware), and the request goes through `ActivityCompat.requestPermissions` with a fixed request code — [PermissionManager.java](https://github.com/Baseflow/flutter-permission-handler/blob/HEAD/permission_handler_android/android/src/main/java/com/baseflow/permissionhandler/PermissionManager.java)
- **Special cases in the same code:** SCHEDULE_EXACT_ALARM goes through `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM`. Calendar full access returns DENIED without prompting when the manifest lacks both READ and WRITE. Notification and Bluetooth statuses have dedicated checkers — [PermissionManager.java](https://github.com/Baseflow/flutter-permission-handler/blob/HEAD/permission_handler_android/android/src/main/java/com/baseflow/permissionhandler/PermissionManager.java)
- **iOS setup:** permissions are compiled in or out through Podfile `GCC_PREPROCESSOR_DEFINITIONS` macros (well known, not re-verified here). Open #1543 (2026-06) "ITMS-90683: Missing purpose string in Info.plist (NSLocationAlwaysAndWhenInUse…)" and #1544 "Swift Package manager issue" show the problem is still live — [issues](https://github.com/Baseflow/flutter-permission-handler/issues)
- **Top issues by comment count:**
  - #1235 "Permission not granted in first time" (23).
  - #1380 "NEW Android Photo and Video Permissions policy" (open, 18).
  - #1243 "Selected Photos Access … Android 34" (open, 18).
  - #1333 "Bluetooth permission on iOS permanently denied" (open, 17).
  - #1457 "Permission.locationAlways.request doesn't wait for selection in system dialog" (open, 16).
  - #1222 "onRequestPermissionsResult is called without results".
  - #1206 "can't distinguish denied vs permanently denied when Android 'Ask every time' option is used" (open).
  - #1145 "Permission.always.status returns permanentlyDenied even when can be requested".
  - #1421 "iOS appTrackingTransparency.request() always returns permanentlyDenied".
  - #1294 "Motion permission isGranted sometimes FALSE on iOS".
  - #1261 "ERROR_ALREADY_REQUESTING_PERMISSIONS".
  - #1126 "Reply already submitted" crash.
  - Source: [issues](https://github.com/Baseflow/flutter-permission-handler/issues)

#### React Native `react-native-permissions` (zoontek)
- **Metadata:** 4,369 stars, MIT, 8 open issues. Latest release 5.7.1 (npm, 2026-12-07). Platforms: iOS, Android, Windows — [repo](https://github.com/zoontek/react-native-permissions), [npm](https://www.npmjs.com/package/react-native-permissions)
- **RESULTS:** `UNAVAILABLE` ("not available on this device / in this context"), `DENIED` ("not been requested / is denied but requestable"), `BLOCKED` ("denied and not requestable"), `GRANTED`, and `LIMITED` ("granted but with limitations", only for iOS Contacts, PhotoLibrary, PhotoLibraryAddOnly and Notifications) — [README](https://github.com/zoontek/react-native-permissions/blob/HEAD/README.md)
- **Decision tree:** "Is the feature available → NO → UNAVAILABLE; granted → GRANTED/LIMITED; Is the permission requestable, or is the platform Android? → NO → BLOCKED; else DENIED". "On Android, the `check` function will never return a `blocked` status. You need to call `request` to obtain that information"; `checkNotifications` and `checkMultiple` carry the same caveat — [README](https://github.com/zoontek/react-native-permissions/blob/HEAD/README.md)
- **API surface:**
  - `check`, `request(permission, rationale?)` (the rationale is Android-only: a native alert object or a custom async function), `checkMultiple` and `requestMultiple`.
  - `checkNotifications` / `requestNotifications(options)` return `{status, settings}`, with options `'alert'|'badge'|'sound'|'carPlay'|'criticalAlert'|'provisional'|'providesAppSettings'`.
  - `openSettings('application'|'notifications'|'alarms'|'fullscreen')`.
  - Android-only `canScheduleExactAlarms()` and `canUseFullScreenIntent()`.
  - iOS-only `openPhotoPicker()` (iOS 14+), `checkLocationAccuracy()` and `requestLocationAccuracy({purposeKey})`, returning `'full'|'reduced'`.
  - Source: [README](https://github.com/zoontek/react-native-permissions/blob/HEAD/README.md)
- **iOS setup:** the Podfile `setup_permissions([...])` compiles only the listed permission handlers, and there is an Expo config plugin with `iosPermissions`. README note on Android 11+ one-time permissions: Android treats the session as active while the app is in use — [README](https://github.com/zoontek/react-native-permissions/blob/HEAD/README.md)
- **Top issues:**
  - #648 "iOS 15 ATT permission not showing up" (23).
  - #714 "checkNotifications returns 'denied' in all cases on Android 13" (18).
  - #815 "cannot request photo library on iOS".
  - #747 "[Android 13] Using OpenSettings, app restarts when user returns" (process kill on permission change).
  - #820 "Crashes in PermissionsModule.onRequestPermissionsResult".
  - #744 and #926 "No permission handler detected".
  - #830 "Apple privacy manifest file".
  - Source: [issues](https://github.com/zoontek/react-native-permissions/issues)

#### Expo permissions (expo-modules-core)
- **`PermissionResponse`:** `{ status: 'granted' | 'undetermined' | 'denied'; expires: 'never' | number; granted: boolean; canAskAgain: boolean }`. "Currently, all permissions are granted permanently" (expires) — [PermissionsInterface.ts](https://github.com/expo/expo/blob/HEAD/packages/expo-modules-core/src/PermissionsInterface.ts)
- **Android `canAskAgain` detection:** `PermissionsService` keeps a SharedPreferences file `"expo.modules.permissions.asked"` (`didAsk(permission)`) and computes `blocked = !shouldShowRequestPermissionRationale(permission)` after asking. A permission that is not granted maps to DENIED only if it `didAsk`, otherwise UNDETERMINED. In short: a persisted "asked" flag plus rationale — [PermissionsService.kt](https://github.com/expo/expo/blob/HEAD/packages/expo-modules-core/android/src/main/java/expo/modules/adapters/react/permissions/PermissionsService.kt)
- **Per-module extensions:**
  - `LocationPermissionResponse = PermissionResponse & { ios?: PermissionDetailsLocationIOS; android?: PermissionDetailsLocationAndroid }`. The Android part carries accuracy (fine or coarse) and the iOS part carries scope; field names were not fully extracted.
  - expo-notifications `IosAuthorizationStatus` includes `PROVISIONAL = 3` and `EPHEMERAL = 4`, plus `allowsAlert` and related settings.
  - Sources: [Location.types.ts](https://github.com/expo/expo/blob/HEAD/packages/expo-location/src/Location.types.ts), [NotificationPermissions.types.ts](https://github.com/expo/expo/blob/HEAD/packages/expo-notifications/src/NotificationPermissions.types.ts)

### Inferences
- Three Android strategies for "permanently denied" exist in the reference libraries:
  1. **Request-only, stateless** (Flutter compares rationale before and after; RN uses BLOCKED only after a request; Accompanist/Calf don't detect it at all).
  2. **Persisted "asked" flag + rationale** (Expo, Grant, Aagya's optional store) — this lets `check()` return NOT_DETERMINED vs PERMANENTLY_DENIED, but goes stale when the user resets "Ask every time", reinstalls, or uses auto-reset.
  3. **Live rationale only** (moko `getPermissionState`), which cannot separate never-asked from blocked.
  Expo and Grant show that strategy 2 is production-viable; Flutter issue #1206 shows the "Ask every time" edge case can break any strategy.
- RN's separation of `UNAVAILABLE` (feature or hardware absent, or not applicable on this OS version) from `DENIED` is something no KMP library models explicitly. Only PermPilot's `ConfigurationError` and Grant's service checks come close.
- RN's dedicated notification API (`{status, settings}` with provisional/critical options) and its location-accuracy API suggest notifications and location deserve richer, type-specific result types rather than one flat enum.

### Gaps
- The full field names of Expo's `PermissionDetailsLocationIOS/Android` and expo-media-library's `accessPrivileges` (`'all'|'limited'|'none'`) were not extracted from source in this session; the media-library field is from prior knowledge and unverified here.
- Flutter iOS Podfile macro details were not re-read from source.

## Q4. Status models across libraries and their Android / iOS mappings (limited, provisional, restricted, approximate vs precise)

### Takeaway
Status models range from 2 states (Accompanist, Calf) to 7 (PermPilot). iOS `restricted` is modeled by Flutter, Aagya, KMPermission and PermPilot; moko folds it into `DeniedAlways`. iOS `limited` photos is modeled by Flutter, RN, KMPermission, PermPilot and Grant (`PARTIAL_GRANTED`). Notification `provisional` is modeled only by Flutter, RN (through notification settings) and Expo (through `IosAuthorizationStatus`); no KMP library models it in its status enum. Android approximate-vs-precise location is handled only by Grant (`PARTIAL_GRANTED`), KMPermission and PermPilot (`Limited(ApproximateLocationOnly)`); moko has an open bug where approximate is treated as denied.

### Cited Findings
| Library | Status values | Never-asked vs permanently-denied (Android check) | iOS restricted | Limited / partial | Provisional notif. | Approx. location |
|---|---|---|---|---|---|---|
| Accompanist | Granted, Denied(shouldShowRationale) | Both are `Denied(false)` — [PermissionsUtil.kt](https://github.com/google/accompanist/blob/HEAD/permissions/src/main/java/com/google/accompanist/permissions/PermissionsUtil.kt) | n/a | no | no | no |
| Calf | Granted, Denied(shouldShowRationale) | Both are `Denied(false)` on Android; on iOS the flag is inverted and NotDetermined is `Denied(false)` — [MutablePermissionState.android.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/MutablePermissionState.android.kt), [LocationPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/location/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/LocationPermissionHelper.kt) | Folded into `Denied(true)` | no | no | separate Fine/Coarse permissions, no partial state |
| moko | NotDetermined, NotGranted, Granted, Denied, DeniedAlways | Check returns NotGranted; DeniedAlways only after a request — [PermissionsControllerImpl.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions/src/androidMain/kotlin/dev/icerock/moko/permissions/PermissionsControllerImpl.kt) | Mapped to DeniedAlways — [LocationPermission.ios.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.ios.kt) | no (#132 open) | no | treated as denied (#191 open) |
| Grant | GRANTED, PARTIAL_GRANTED, DENIED, DENIED_ALWAYS, NOT_DETERMINED, BUSY | Persisted requested-flag + rationale — [PlatformGrantDelegate.android.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/androidMain/kotlin/dev/brewkits/grant/impl/PlatformGrantDelegate.android.kt) | not verified | PARTIAL_GRANTED (Android 14 media) | not verified | PARTIAL_GRANTED |
| KMPermission | Granted, Limited, Denied, PermanentlyDenied, Restricted, NotDetermined | README claims a "reliable Denied versus PermanentlyDenied split on Android" (mechanism not verified) — [README](https://github.com/Ahmadhussain0335/KMPermission/blob/HEAD/README.md) | Restricted | Limited (photos, contacts, write-only calendar, approximate location) | no | Limited |
| Aagya | NotDetermined, Granted, Denied(canAskAgain), Restricted; results add Cancelled, PolicyExhausted | Stateless by default, optional store — [README](https://github.com/ksharma-xyz/aagya/blob/HEAD/README.md) | Restricted | no | no | no |
| PermPilot | NotDetermined, Granted, Denied(canRequestAgain), PermanentlyDenied, Restricted, Limited(reason), ConfigurationError(reason) | Optional `PermissionPersistence` — [PermissionState.kt](https://github.com/AlirezaJavan/PermPilot/blob/HEAD/permpilot-core/src/commonMain/kotlin/io/github/alirezajavan/permpilot/PermissionState.kt) | Restricted | Limited(PartialMediaAccess, SelectedContactsOnly) | no | Limited(ApproximateLocationOnly) |
| Sentinel | Granted, NotDetermined, Denied(shouldShowRationale), PermanentlyDenied | not verified — [PermissionStatus.kt](https://github.com/sitharaj88/sentinel-kmp/blob/HEAD/sentinel/src/commonMain/kotlin/in/sitharaj/sentinel/PermissionStatus.kt) | no | no | no | no |
| Flutter permission_handler | denied, granted, restricted, limited, permanentlyDenied, provisional | Request-only (rationale compared before and after) — [permission_status.dart](https://github.com/Baseflow/flutter-permission-handler/blob/HEAD/permission_handler_platform_interface/lib/src/permission_status.dart) | restricted | limited (iOS 14+ / Android 14+ photos) | provisional | not in the enum (separate location-accuracy handling not verified) |
| react-native-permissions | UNAVAILABLE, DENIED, BLOCKED, GRANTED, LIMITED | Request-only — [README](https://github.com/zoontek/react-native-permissions/blob/HEAD/README.md) | folded into BLOCKED | LIMITED (iOS Contacts, Photos, PhotosAddOnly, Notifications) | via `requestNotifications(['provisional'])` / settings | separate `checkLocationAccuracy` ('full'/'reduced', iOS 14+) |
| Expo | granted, undetermined, denied + canAskAgain, expires | Persisted "asked" SharedPreferences — [PermissionsService.kt](https://github.com/expo/expo/blob/HEAD/packages/expo-modules-core/android/src/main/java/expo/modules/adapters/react/permissions/PermissionsService.kt) | not verified | per module (media-library) | `IosAuthorizationStatus.PROVISIONAL/EPHEMERAL` — [NotificationPermissions.types.ts](https://github.com/expo/expo/blob/HEAD/packages/expo-notifications/src/NotificationPermissions.types.ts) | per-module android/ios details — [Location.types.ts](https://github.com/expo/expo/blob/HEAD/packages/expo-location/src/Location.types.ts) |

- moko iOS location mapping: `AuthorizedAlways` → Granted; `AuthorizedWhenInUse` → Granted, or NotGranted for BACKGROUND_LOCATION; `NotDetermined` → NotDetermined; `Denied`/`Restricted` → DeniedAlways — [LocationPermission.ios.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.ios.kt)
- Calf iOS location mapping: `Authorized`/`AlwaysAuthorized`/`WhenInUse` → Granted; `NotDetermined` → `Denied(false)`; `Denied`/other → `Denied(true)` — [LocationPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/location/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/LocationPermissionHelper.kt)

### Inferences
- A model that covers every case seen in the reference libraries is:
  - `NotDetermined`, `Granted`, `Limited(reason)`, `Denied(canAskAgain)` (or `Denied` plus `PermanentlyDenied`), `Restricted`, and `Unavailable`/`NotApplicable`.
  - Provisional notifications either as `Limited(Provisional)` or in a notification-specific result.
  - Any status from an Android `check()` should carry a confidence flag, or a documented rule that `PermanentlyDenied` is only known after a request unless an "asked" store is enabled.
- Approximate location is better modeled as `Limited(ApproximateOnly)` on a single LOCATION permission (as Grant, PermPilot and KMPermission do) than as two independent permissions (moko and Calf), because Android 12+ lets the user downgrade a FINE request to COARSE.

### Gaps
- Grant's iOS mapping for `restricted` and provisional notifications, and KMPermission's Android permanently-denied mechanism, were not verified in source.
- Flutter's handling of Android approximate location (`locationWhenInUse` with coarse-only) was not checked in source.

## Q5. Common pitfalls and complaints in issue trackers

### Takeaway
The same failure classes recur in every ecosystem:
- Android permanently-denied false positives and negatives (the "Ask every time" reset, the first-request rationale=false ambiguity, dialog dismissed by tapping outside).
- Missing iOS `Info.plist` purpose strings, either crashing at runtime or causing ITMS-90683 rejections because unused frameworks are linked.
- iOS location callbacks that never resume or are delivered late.
- Status not refreshing after returning from Settings.
- Notification permission below Android 13 and multi-permission rationale semantics.
- Missing or misbound Activity / lifecycle (`bind` not called, non-`ComponentActivity` contexts, preview crashes).

### Cited Findings
- **Permanently-denied false positives / ambiguity:**
  - Flutter #1206 "can't distinguish denied vs permanently denied when Android 'Ask every time' option is used" (open), #1145 "status returns permanentlyDenied even when can be requested" and #1421 "ATT request always returns permanentlyDenied" — [Flutter issues](https://github.com/Baseflow/flutter-permission-handler/issues)
  - moko #155 "Requesting permission always returns DeniedAlwaysException even when already enabled", #178 "GALLERY returns NotGranted and then DeniedAlways (API 35)" and #144 "Camera permission always denied" — [moko issues](https://github.com/icerockdev/moko-permissions/issues)
  - Calf #284 "Permanently denied permission not working" — [Calf issues](https://github.com/MohamedRejeb/Calf/issues?q=permission)
  - Grant #41 "'Open Settings' is still not possible if permission has been denied twice" — [Grant issues](https://github.com/brewkits/Grant/issues?q=is%3Aissue)
  - Accompanist #1207 "'Ask every time' doesn't trigger a state change" — [Accompanist issues](https://github.com/google/accompanist/issues?q=permission)
- **Cancelled or dismissed dialogs:** compose-permissionx documents that a dialog cancelled by tapping outside, or a system auto-deny, returns denied with `shouldShowRationale = false`, which looks like a permanent denial. moko maps an empty result map to `RequestCanceledException` (#92 "RequestCanceledException is thrown on App launch") — [compose-permissionx README](https://github.com/eygraber/compose-permissionx), [moko #92](https://github.com/icerockdev/moko-permissions/issues/92)
- **Process death and restarts:**
  - Grant #55 "Permission request is swallowed on app restart on Android"; Grant now uses `SavedStateHandle` in its headless Activity — [Grant #55](https://github.com/brewkits/Grant/issues/55), [GrantRequestActivity.kt](https://github.com/brewkits/Grant/blob/HEAD/grant-core/src/androidMain/kotlin/dev/brewkits/grant/impl/GrantRequestActivity.kt)
  - RN #747 "[Android 13] Using OpenSettings, app restarts when user returns". Android kills the process when a permission is revoked in Settings — [RN #747](https://github.com/zoontek/react-native-permissions/issues/747)
  - Flutter #1222 "onRequestPermissionsResult is called without results", #1126 "Reply already submitted" crash and #1261 "ERROR_ALREADY_REQUESTING_PERMISSIONS" all come from concurrent or duplicated requests — [Flutter issues](https://github.com/Baseflow/flutter-permission-handler/issues)
- **Lifecycle / Activity binding:**
  - moko #116 "activityResultLauncher is null, `bind` function was never called", #94 "When bind is not called … doesn't do anything", #186 "Avoid requiring binding when checking permission state", #192 "Crash in BindEffect when LocalContext is wrapped as ContextThemeWrapper", #106 "ClassCastException … cannot be cast to FragmentActivity" (pre-0.18) and #99 "PermissionsController and ViewModel not working in iOS" — [moko issues](https://github.com/icerockdev/moko-permissions/issues)
  - Accompanist #1498 "Preview breaks … no activity context" — [Accompanist #1498](https://github.com/google/accompanist/issues/1498)
- **iOS location delegate problems:**
  - moko #177 "Requesting location permission suspends forever on iOS" (fixed in 0.20.0), #129 "Permission Request Not Dispatching onSuccess() on first attempt on iOS", #100 "iOS Permissions are granted but permission state is NotDetermined" and #139 "BACKGROUND_LOCATION is not working". moko keeps one singleton delegate with a single nullable callback — [moko #177](https://github.com/icerockdev/moko-permissions/issues/177), [LocationManagerDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationManagerDelegate.kt)
  - Flutter #1457 "locationAlways.request doesn't wait for selection in system dialog" (open). Background: iOS shows the "Always" upgrade prompt provisionally or deferred — [Flutter #1457](https://github.com/Baseflow/flutter-permission-handler/issues/1457)
  - Calf #229 "Permission.FineLocation not working on iOS" and #276 "All the permissions doesn't work on iOS in 0.7.1" — [Calf issues](https://github.com/MohamedRejeb/Calf/issues?q=permission)
- **Missing Info.plist / unused frameworks (App Store):**
  - moko #103 (App Store rejects undescribed permissions; 11 comments; fixed by the 0.19.0 module split) and #142 "iOS Binary rejected for using permission i don't need" — [moko #103](https://github.com/icerockdev/moko-permissions/issues/103)
  - Grant #25, #38, #45 and #91 (CoreLocation linked even if unused, ITMS-90683) — [Grant #91](https://github.com/brewkits/Grant/issues/91)
  - Calf #253 "Missing purpose string in Info.plist" — [Calf #253](https://github.com/MohamedRejeb/Calf/issues/253)
  - Flutter #1543 ITMS-90683 (2026-06) — [Flutter #1543](https://github.com/Baseflow/flutter-permission-handler/issues/1543)
  - RN #830 "Apple privacy manifest file" — [RN #830](https://github.com/zoontek/react-native-permissions/issues/830)
  - Grant validates Info.plist keys before requesting to avoid a `SIGABRT` — [Grant README](https://github.com/brewkits/Grant/blob/HEAD/README.md)
- **iOS crashes on unknown enum values:** moko #153 "iOS 18 crash ContactsPermissionDelegate - unknown authorization status" (iOS 18 added `CNAuthorizationStatusLimited`), and 0.19.0 "fix restricted state crash on iOS". moko location code still has `else -> error("unknown location authorization status")` — [moko #153](https://github.com/icerockdev/moko-permissions/issues/153), [release 0.19.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.19.0), [LocationPermission.ios.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.ios.kt)
- **Notifications:**
  - Below Android 13: moko maps `areNotificationsEnabled()` to Granted/DeniedAlways — [NotificationPermission.android.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-notifications/src/androidMain/kotlin/dev/icerock/moko/permissions/notifications/NotificationPermission.android.kt)
  - Calf #168 "Notification Permission on Android 12 and below" and #191 "RemoteNotification PermissionStatus is always Granted for Android" — [Calf issues](https://github.com/MohamedRejeb/Calf/issues?q=permission)
  - RN #714 "checkNotifications returns 'denied' in all cases on Android 13"; RN requires targetSdk 33 for a runtime request — [RN #714](https://github.com/zoontek/react-native-permissions/issues/714), [README](https://github.com/zoontek/react-native-permissions/blob/HEAD/README.md)
  - Accompanist #1740 "onPermissionsResult isn't triggered on POST_NOTIFICATIONS (API 33)" — [Accompanist issues](https://github.com/google/accompanist/issues?q=permission)
  - moko #61 / #64 / #134 / #141: iOS REMOTE_NOTIFICATION wrong check, or crash on "Don't Allow" — [moko issues](https://github.com/icerockdev/moko-permissions/issues)
- **Refresh after Settings:** Calf #411 "iOS Permission state not update coming back from setting" and #313 "Refresh permission state on iOS on ON_RESUME"; Flutter #1127 "returns 'denied' even though I have allowed it in the application settings" — [Calf issues](https://github.com/MohamedRejeb/Calf/issues?q=permission), [Flutter issues](https://github.com/Baseflow/flutter-permission-handler/issues)
- **Android 14 partial media access:** Flutter #1243 "Selected Photos Access enabled error on Android 34" and #1380 (Google Play photo/video policy); moko #178 — [Flutter issues](https://github.com/Baseflow/flutter-permission-handler/issues)
- **Multi-permission semantics:** Accompanist #1781 (group `shouldShowRationale` true despite members `Denied(false)`); moko #29 / #122 (no multi-request); moko checks rationale only for `permissions.keys.first()` — [Accompanist issues](https://github.com/google/accompanist/issues?q=permission), [PermissionsControllerImpl.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions/src/androidMain/kotlin/dev/icerock/moko/permissions/PermissionsControllerImpl.kt)
- **Bluetooth:** Flutter #1333 "Bluetooth permission on iOS permanently denied" and #1248 "Android 13 Bluetooth"; moko #119 / #164 (Bluetooth state on iOS 17); Calf #205 "iOS: broken Bluetooth permission states". Background: CBManager authorization requires instantiating a CBCentralManager, which may show the prompt — [Flutter issues](https://github.com/Baseflow/flutter-permission-handler/issues), [moko issues](https://github.com/icerockdev/moko-permissions/issues), [Calf issues](https://github.com/MohamedRejeb/Calf/issues?q=permission)
- **Background location sequencing:** Calf #281 "Manage ACCESS_BACKGROUND_LOCATION"; moko #139 "BACKGROUND_LOCATION is not working" (moko requests background together with foreground on API 30+) — [moko LocationPermission.android.kt](https://github.com/icerockdev/moko-permissions/blob/HEAD/permissions-location/src/androidMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.android.kt)
- **Opening Settings on new iOS versions:** moko #185 "iOS 26 Unable to jump to location settings" and #128 "Cannot open settings in iOS 18" — [moko issues](https://github.com/icerockdev/moko-permissions/issues)

### Inferences
- For kmp-permission, the issue data maps to concrete design requirements:
  1. Never `error()` on an unknown iOS enum value; map unknown values to a safe status.
  2. Isolate each iOS framework in its own artifact or source set, and validate Info.plist keys before calling a request API.
  3. Hold a strong reference to iOS delegates for the whole request and support concurrent awaiters, or serialize requests.
  4. Re-read status on foreground / `ON_RESUME`.
  5. Serialize Android requests and survive process death (a request id in SavedState, or a headless Activity).
  6. Do not infer "permanently denied" from rationale = false on first use.
  7. Request Android background location as a separate second step.
  8. Treat dismissed or empty results as `Cancelled`, not as a denial.
  9. Model notifications below API 33 through `areNotificationsEnabled()`.
- The lifecycle and binding pain in moko (2 s timeout, `bind` required even for `check`) suggests `check()` should need only an application `Context` on Android and should not require an Activity, accepting that rationale-based refinement needs one.

### Gaps
- Issue counts are a snapshot of each repo's most-commented issues (the top 150–300 by recency, sorted by comment count), not an exhaustive survey.
- Some issue titles were read without opening the threads, so root causes stated in the inferences above come from reading the code plus general platform knowledge, not confirmed in every thread.
