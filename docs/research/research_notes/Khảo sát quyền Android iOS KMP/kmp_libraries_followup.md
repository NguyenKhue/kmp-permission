# KMP permission libraries: follow-up (inventory gaps, unverified mechanisms, official efforts), as of 2026-12-10

Method note: this extends `kmp_libraries.md` and does not repeat it. Repo metadata comes from the GitHub REST API through `gh`, pulled on 2026-12-10. Source was read with `gh api repos/<repo>/contents/<path>`, either at the default branch or at the release tag named in each finding. Grant was read at tag `v3.0.0`, KMPermission at `v0.3.0`, and Calf at HEAD (latest release v0.14.0, 2026-09-13). Maven POMs were read as text from repo1.maven.org, and no jar or other binary was downloaded. klibs.io renders on the client, so its search was run in the built-in browser and the project links were read from the DOM. Its cookie banner was not accepted. `blob/HEAD` links point at the default branch.

Search coverage and its limits:
- GitHub repo search ran about 25 queries, plus topic filters (`kotlin-multiplatform`, `kmp`, `compose-multiplatform`, `kmm`, `cmp`), and hit the search rate limit once.
- klibs.io was searched for "permission" and "permissions", about 70 projects each.
- On Maven Central, `search.maven.org/solrsearch` answered for `q=permission` (184 hits, but the index is stale: it holds no 2026 KMP permission artifacts, not even moko). `central.sonatype.com/api/internal/browse/components` was blocked by Cloudflare. Maven Central directory listings were read for the three Maven-only groups.
- `gh search code` was not run. The search budget went to repo and topic queries, and klibs.io turned out to be the better index.

## Q1. Completeness sweep: KMP permission libraries the first survey missed

### Takeaway
The first survey missed one long-lived, substantial library: **Kaluga's `permissions` modules** (splendo, 401 stars, Apache-2.0, since 2019, release 1.6.0 in Feb 2026). It also missed a group of small 2025–2026 libraries:
- lynxal/KMM-Permissions
- the-inkwell/kotlin-permissions (a moko descendant)
- big-gates/device-manager-kmp
- hristogochev/perk
- NativeCmpKit (a Calf fork)
- kmp-kaiteki permissions
- Thernal/permissions-kit
- oooplatform/runtime_permission_handler
- azisanw19/kmp-utilities (Feinn)
- Chaintech CMPEasyPermission (62 stars; it is the source of `network.chaintech:cmp-easy-permission`)

None of them changes the earlier conclusion: moko and Calf are still the only widely adopted options. Kaluga is the only older framework with a full state-machine design and a headless Activity.

### Cited Findings

#### New rows with substance (metadata from GitHub API, 2026-12-10)
| Library | Stars | Last release / date | License | Targets | Status model | Request style | Android Activity strategy | iOS approach | Verdict |
|---|---|---|---|---|---|---|---|---|---|
| [splendo/kaluga](https://github.com/splendo/kaluga) `permissions/*` | 401 | 1.6.0 (2026-02-05); 2.0.0-alpha.1213 (2026-07-08, prerelease); pushed 2026-12-09 | Apache-2.0 | android, iOS, macOS, tvOS, watchOS, js, wasmJs | `PermissionState` state machine: `Uninitialized / Deinitialized / Initializing / Allowed / Denied.Locked / Denied.Requestable` | `Flow<PermissionState>` from a `PermissionStateRepo`, and a `Flow.request(): Boolean` extension. Status is **polled** on a timer (`startMonitoring(interval)`) | Headless `PermissionsActivity : AppCompatActivity`, started from the app context with `FLAG_ACTIVITY_NEW_TASK`. Uses legacy `ActivityCompat.requestPermissions`; denied without rationale is mapped to `DENIED_DO_NOT_ASK` (Locked). A permission missing from the manifest is reported as locked | Per-permission managers. Location uses a `CLLocationManager` delegate (`locationManagerDidChangeAuthorization`). `Denied` and `Restricted` both map to `PermissionDenied(locked=true)`. A missing Info.plist key is reported as `Restricted` (location) | Mature and multi-target, but part of a large framework with its own architecture (KalugaState, polling). It is a design reference, not a dependency candidate |
| [Chaintech-Network/CMPEasyPermission](https://github.com/Chaintech-Network/CMPEasyPermission) | 62 | Maven 1.0.3 (lastUpdated 2025-07-08); pushed 2025-07-11 | no GitHub license file; POM says MIT | android, iosArm64/X64/SimArm64 | Boolean only (`isGranted: (Boolean) -> Unit`) | Compose-only `@Composable RequestPermission(permission, openSetting, deniedDialogTitle, deniedDialogDesc, isGranted)` with a built-in Material3 "denied" dialog | Wraps Accompanist `rememberPermissionState`. Permanently denied is computed as `!shouldShowRequestPermissionRationale && !granted` in the result callback. Activity comes from `findActivity()` | One `LocationManager : CLLocationManagerDelegateProtocol` that calls `requestAlwaysAuthorization()` **and** `requestWhenInUseAuthorization()` back to back. `Denied` and `Restricted` lead to the dialog or `false` | A UI convenience, not a library to build on |
| [lynxal/KMM-Permissions](https://github.com/lynxal/KMM-Permissions) | 10 | klibs lists 0.0.7 (about 3 months ago); tags v0.0.6 and v0.0.5; pushed 2026-09-17 | MIT | android, iOS | `enum PermissionState { UNKNOWN, UNAVAILABLE, UNDETERMINED, GRANTED, DENIED, DENIED_ALWAYS }` | moko-style `PermissionsController { suspend requestPermission(p); suspend requestPermissionState(p); suspend isGranted(p); suspend openAppSettings() }`. Denial is signalled by exceptions (`PermissionDeniedException`, `PermissionDeniedPermanentlyException`, `PermissionRequestCancelledException`, `BluetoothTurnedOffException`, …) | Compose `BindEffect(controller)` calls `controller.Register()` (moko pattern) | not read | Effectively a moko reimplementation that adds `UNAVAILABLE` and `LOCAL_NETWORK`. Permissions: FINE/COARSE_LOCATION, BLUETOOTH_LE/SCAN/ADVERTISE/CONNECT, NOTIFICATIONS, READ/WRITE_STORAGE, GALLERY, CAMERA, LOCAL_NETWORK |
| [the-inkwell/kotlin-permissions](https://github.com/the-inkwell/kotlin-permissions) (Maven `eu.codlab`) | 1 | tag v1.17.0-alpha0; klibs lists 1.17.0-alpha5 (about 7 months ago); pushed 2026-05-06 | MIT | android, iOS, JVM, JS, macOS, Linux, Windows | `enum PermissionState { NotDetermined, Granted, Denied, DeniedAlways, NotGranted }` (moko's enum) | moko-style controller, split into modules (bluetooth, camera, contacts, gallery, location, microphone, motion, notifications, storage) | moko-derived (activity-bound controller) | moko-derived | A multi-target fork of moko (author codlab also has the 2023 fork [codlab/moko-permissions](https://github.com/codlab/moko-permissions)). Alpha only |
| [big-gates/device-manager-kmp](https://github.com/big-gates/device-manager-kmp) | 0 | 0.0.1 (2026-01-15), single push | none | android, iOS | `sealed class PermissionStatus { Granted, Denied, PermanentlyDenied, Restricted, Limited, NotDetermined }` | `expect object PermissionHandler { suspend checkStatus; suspend request(p); suspend request(list): Map; suspend shouldShowRationale; suspend openAppSettings }` plus extensions (`Permission.request()`) | not read | not read | Good status shape, but a single release with no license. Abandoned |
| [hristogochev/perk](https://github.com/hristogochev/perk) | 0 | 0.2.0 (2026-05-21) | MIT | android, iOS | `PermissionStatus { Granted, TemporarilyDeclined, PermanentlyDeclined }` | Compose `rememberPermissionRequestLauncher(onPermissionStatusChanged: (Permission, PermissionStatus) -> Unit)` with `launch(vararg)`, and a `PermissionChecker`. Ships a `PermissionDeclinedDialog` | not read | not read | Tiny, Compose-only |
| [NativeCmpKit/NativeCmpKit](https://github.com/NativeCmpKit/NativeCmpKit) `nativecmpkit-permissions` | 0 | v0.1.0-preview.1 (2026-11-18); repo created 2026-10-24 | Apache-2.0 | android, iOS, desktop, … | Inherits Calf's `PermissionStatus` and adds `PermissionDetails` and per-permission "Policy" helpers (e.g. `BackgroundLocationPermissionPolicy`) | Compose state (Calf API), rebuilt over a `PermissionBackend { query; request; onRefresh; openSettings; dispose }` | Calf-derived | Calf-derived | "Independent … toolkit, derived from Calf with preserved Apache-2.0 attribution" (repo description). Brand new, preview only |
| [kroegerama/kmp-kaiteki](https://github.com/kroegerama/kmp-kaiteki) `permissions` | 1 | v1.9.12 (2026-11-25) | Apache-2.0 | android, iOS, JVM | `PermissionStatus { Granted, Denied(shouldShowRationale) }`, `@ExperimentalKaitekiPermissionsApi` | An Accompanist clone: `rememberPermissionState(permission: String, onPermissionResult: (Boolean) -> Unit, permissionPreviewStatus)` with a preview stub | not read | not read | An Accompanist-shaped module inside a helper toolkit |
| [Thernal/permissions-kit](https://github.com/Thernal/permissions-kit) | 0 | none (pushed 2026-10-30) | MIT | android, iOS | `PermissionStatus { Granted, Limited, NotDetermined, ShouldShowRationale, Denied, Restricted }` | Compose `rememberPermissionState` / `MultiPermissionState`, with an api/impl module split and a `PreviewPermissionStateProvider` | `AndroidPermissionPlatform` (not read) | not read | Has an api/impl split, but no release |
| [oooplatform/runtime_permission_handler](https://github.com/oooplatform/runtime_permission_handler) | 0 | klibs lists 0.0.1 (about 5 months ago); pushed 2026-07-10 | MIT | android, iOS | Boolean only | `expect object PermissionHandler { requestSingle(p, (Boolean)->Unit); requestMultiply(...): Map<Permission,Boolean>; requestMultiplySequential(...) }` (callback style) | not read | not read | Not worth tracking |
| [azisanw19/kmp-utilities](https://github.com/azisanw19/kmp-utilities) `core/utilities/permission` | 6 | 1.2.0 (2025-07-12) | Apache-2.0 | many | `FeinnPermissionStatus { Granted, Denied(shouldShowRationale), Unknown }` | Accompanist-style `FeinnPermissionState` | Accompanist-style (`FeinnMutablePermissionState`) | not read | An Accompanist clone with an `Unknown` state, inside a utilities bundle |
| [Instah-io/Auron](https://github.com/Instah-io/Auron) `Permissions` | 0 | none (pushed 2026-03-12) | MIT | android (+ common) | not read | `ConfiguredPermission`, `PermissionManager` in its SDK | not read | not read | An Android-first "simplified development" SDK. Not evaluated further |

#### Permission handling inside feature libraries (not standalone permission libraries)
- **Location:**
  - [jordond/compass](https://klibs.io/project/jordond/compass) (462 stars, 4.0.2): a location toolkit that handles its own permission.
  - [LivotovLabs/anchor](https://github.com/LivotovLabs/anchor) (9 stars, v0.0.1, 2026-02-02): has its own `AnchorPermissionActivity`.
  - [mamon-aburawi/Geolocation-KMP](https://github.com/mamon-aburawi/Geolocation-KMP) (4 stars, 1.0.1).
  - [eltonkola/ku](https://github.com/eltonkola/ku) (0.0.5).
  - [coderwise/libs-mobile](https://github.com/coderwise/libs-mobile) `permissions` (see Q2).
- **Camera:**
  - [avan1235/compose-extensions](https://github.com/avan1235/compose-extensions) `camera-permission` (8 stars; Maven `in.procyk.compose:camera-permission` with `-iosarm64`/`-iossimulatorarm64` variants, v1.12.1.4, 2026-10-02).
  - [PopradiArpad/ensure-camera-permission](https://github.com/PopradiArpad/ensure-camera-permission) (see Q2).
  - [ismoy/ImagePickerKMP](https://klibs.io/project/ismoy/ImagePickerKMP) (235 stars).
- **Notifications:**
  - [jerrya/notifykt](https://github.com/jerrya/notifykt) (3 stars, last push 2024-12-12).
  - [CharLEE-X/NotifiKations](https://github.com/CharLEE-X/NotifiKations) (0.0.1, 2023).
  - [lokal-app/lokal-core-mobile](https://github.com/lokal-app/lokal-core-mobile) `permissions` (core-v1.0.0-rc.3, 2026-12-09). It covers only Microphone, Notifications and FullScreen, through a `PermissionStep.ShowDialog/OpenSettings` guide, and its settings targets include `XIAOMI_SHOW_ON_LOCK_SCREEN` and `VIVO_LOCK_SCREEN_DISPLAY`.
- **Toolkit:** [jamal-wia/KMPToolkit](https://github.com/jamal-wia/KMPToolkit) (17 stars, 7.0.0 on 2026-12-01) handles permissions inside its audio, location and notification modules.
- **moko wrapper:** [Lavmee/LVM-KMP](https://github.com/Lavmee/LVM-KMP) `runtime/decompose-permissions` (v0.7.0, 2026-11-30) wraps moko-permissions (`api(libs.moko.permissions)` in its build file) for Decompose.
- Source: [klibs.io search "permission"](https://klibs.io/?query=permission), [klibs.io search "permissions"](https://klibs.io/?query=permissions)

#### Demos, tutorials and stubs (one line)
[AhmedOmara14/CMP-Permissions](https://github.com/AhmedOmara14/CMP-Permissions) (23 stars, a moko demo), [charlee-dev/KMM_Permissions-Medium](https://github.com/charlee-dev/KMM_Permissions-Medium) (23 stars), [philipplackner/CMP-PermissionHandling](https://github.com/philipplackner/CMP-PermissionHandling) (14 stars, 2024), [santimattius/cmp-permissions-sample](https://github.com/santimattius/cmp-permissions-sample) (7 stars, archived), raheemadamboev/moko-permissions-demo, himanshuGaur684/Location_Permission_KMP, yoesuv/KMP-Picker-Permission, YANKAMKEVIN/permission-onboarding-lab, Verse-Innovation/kmm-permissions (a one-day 2024 repo with only Android library code), ThunderNetworkRaD/permissioner (two commonMain files, `Permission.kt` and `PermissionList.kt`, no platform code) and accelforce/accompanist (a 2022 KMP fork of Accompanist, last push 2022-03-04). Repo metadata comes from `gh api repos/<repo>` on 2026-12-10.

#### Other observations
- klibs.io lists KMPermission, PermPilot, Aagya, kPermissions, Grant, moko, Calf and Kmm-Permissions, but **does not list Sentinel or heimdall** under "permission"/"permissions". klibs.io describes itself as "The official search for Kotlin Multiplatform libraries" — [klibs.io](https://klibs.io/?query=permission)
- The klibs "Dependents" column (the only adoption signal besides stars) on 2026-12-10: moko-permissions 10, Calf 4, compass 1, ImagePickerKMP 2, Grant 0, KMPermission and the rest 0 — [klibs.io](https://klibs.io/?query=permission)
- The stale `search.maven.org` index for `q=permission` holds only one KMP permission artifact family besides those already known: `in.procyk.compose:camera-permission` (1.6.10.1, 2024-05-27; variants android, desktop, iosarm64, iossimulatorarm64, iosx64, wasm-js). The rest of the 184 hits are Android-only, Spring/JWT or OSGi artifacts — [search.maven.org query](https://search.maven.org/solrsearch/select?q=permission&rows=200&wt=json)

### Inferences
- Kaluga is the only library in the KMP space with a status **state machine**: Locked vs Requestable, Initializing, and explicit monitoring start and stop. It is also the only one besides Grant that uses a **headless Activity**. Its legacy `requestPermissions` call and polling timer are dated, but its Locked/Requestable split is the same idea as Aagya's `Denied(canAskAgain)`.
- The 2026 crop keeps reinventing one of two shapes. One is moko's controller with exceptions (lynxal, the-inkwell, LVM). The other is Accompanist's `Granted | Denied(shouldShowRationale)` (Calf, NativeCmpKit, kaiteki, Feinn, coderwise, CMPEasyPermission). Only device-manager-kmp, Thernal, KMPermission, PermPilot, Grant and Aagya have a `Restricted`/`Limited`/`PermanentlyDenied`-style model. That supports the earlier conclusion that a well-maintained "Compose-free core + Compose module" library with a rich status model is still missing.
- With zero dependents on klibs for every newcomer, Grant included, nothing new has adoption.

### Gaps
- `gh search code` for `actual` implementations (`CLLocationManager` + `ActivityResultContracts`) was not run, so libraries that never use the word "permission" in their name or description could still be missing.
- `central.sonatype.com` search was blocked (Cloudflare), and `search.maven.org` is stale for 2026, so Maven-only artifacts published in 2026 with no klibs or GitHub presence may be missing.
- The Android and iOS strategies of perk, device-manager-kmp, Thernal, oooplatform and lynxal (iOS side) were not read.

## Q2. The three Maven-only artifacts: POMs and sources

### Takeaway
All three now have a known source repo through their POM `scm` and `url` fields.
- `network.chaintech:cmp-easy-permission` maps to Chaintech-Network/CMPEasyPermission: Compose-only and boolean.
- `com.coderwise.libs:permissions` maps to coderwise/libs-mobile: an Accompanist-shaped, location-centric module inside an app-family monorepo.
- `io.github.popradiarpad:ensure-camera-permission` maps to PopradiArpad/ensure-camera-permission: a single opinionated camera composable.

None is a general permission library.

### Cited Findings
- **`network.chaintech:cmp-easy-permission`:**
  - **POM 1.0.3:** name "CMP Easy Permission", description "Easy CMP Permission Library for Compose Multiplatform", url and scm `github.com/Chaintech-Network/CMPEasyPermission`, inceptionYear 2024, license MIT, developer "Mobile Innovation Network". Runtime dependencies are Compose runtime/foundation/material3/resources 1.8.2, Kotlin 2.2.0 and `network.chaintech:sdp-ssp-compose-multiplatform` — [POM](https://repo1.maven.org/maven2/network/chaintech/cmp-easy-permission/1.0.3/cmp-easy-permission-1.0.3.pom)
  - **Versions:** 1.0.0 to 1.0.3, lastUpdated 2025-07-08. Variants are `-android`, `-iosarm64`, `-iossimulatorarm64` and `-iosx64` — [maven-metadata.xml](https://repo1.maven.org/maven2/network/chaintech/cmp-easy-permission/maven-metadata.xml), [group listing](https://repo1.maven.org/maven2/network/chaintech/)
  - **Repo:** 62 stars, created 2024-07-17, last push 2025-07-11, no license on GitHub. The earlier survey's 404 came from guessing `Chaintech-Network/cmp-easy-permission` instead of `CMPEasyPermission` — [repo](https://github.com/Chaintech-Network/CMPEasyPermission)
  - **API:**
    - `expect enum class PermissionState` is the permission *list* despite its name: STORAGE, CAMERA, RECORD_AUDIO, ACCESS_FINE/COARSE_LOCATION, POST_NOTIFICATIONS, ACTIVITY_RECOGNITION, phone, call-log, SMS and MMS permissions, READ/WRITE_CALENDAR, READ/WRITE_CONTACTS, GET_ACCOUNTS, ACCESS_MEDIA_LOCATION and BLUETOOTH.
    - The entry point is `@Composable expect fun RequestPermission(permission, openSetting: Boolean, deniedDialogTitle, deniedDialogDesc, isGranted: (Boolean) -> Unit)`.
    - Sources: [PermissionState.kt](https://github.com/Chaintech-Network/CMPEasyPermission/blob/main/cmpeasypermission/src/commonMain/kotlin/network/chaintech/cmpeasypermission/PermissionState.kt), [RequestPermission.kt](https://github.com/Chaintech-Network/CMPEasyPermission/blob/main/cmpeasypermission/src/commonMain/kotlin/network/chaintech/cmpeasypermission/RequestPermission.kt)
  - **Android:** Accompanist `rememberPermissionState` (`@OptIn(ExperimentalPermissionsApi::class)`). Permanently denied means `!shouldShowRequestPermissionRationale(activity, permission) && !isPermissionGranted`, evaluated in the result callback, which then shows a settings dialog — [SinglePermissions.kt](https://github.com/Chaintech-Network/CMPEasyPermission/blob/main/cmpeasypermission/src/androidMain/kotlin/network/chaintech/cmpeasypermission/component/SinglePermissions.kt)
  - **iOS location:** `requestLocationAuthorization` calls `locationManager.requestAlwaysAuthorization()` and then `requestWhenInUseAuthorization()`. It reads status through the deprecated class method `CLLocationManager.authorizationStatus()` and treats `Denied` and `Restricted` the same — [LocationManager.kt](https://github.com/Chaintech-Network/CMPEasyPermission/blob/main/cmpeasypermission/src/iosMain/kotlin/network/chaintech/cmpeasypermission/permissions/LocationManager.kt)
- **`com.coderwise.libs:permissions`:**
  - **POM 0.6.1:** name "Coderwise Permissions", description "Cross-platform runtime permission state (location) for Compose Multiplatform.", url and scm `github.com/coderwise/libs-mobile`, inceptionYear 2026, Apache-2.0. Dependencies are Kotlin 2.4.21, coroutines 1.11.0, **koin-core 4.2.2** and Compose runtime/ui 1.12.2 — [POM](https://repo1.maven.org/maven2/com/coderwise/libs/permissions/0.6.1/permissions-0.6.1.pom)
  - **Versions:** 0.1.0 to 0.6.1, lastUpdated 2026-11-17. The repo has 0 stars, was created 2026-06-17 and was pushed 2026-12-10; tags run `permissions-v0.1.0` to `permissions-v0.6.1`. The group also publishes billing, camera, database, filepicker, location, map and other modules — [maven-metadata.xml](https://repo1.maven.org/maven2/com/coderwise/libs/permissions/maven-metadata.xml), [group listing](https://repo1.maven.org/maven2/com/coderwise/libs/), [repo](https://github.com/coderwise/libs-mobile)
  - **API:** `sealed interface PermissionStatus { Granted; Denied(shouldShowRationale) }` plus a helper `isDeadEndAfter(before)`. There is one Compose state per permission: Location, BackgroundLocation, BluetoothConnect, Camera and Notification (`rememberLocationPermissionState(): LocationPermissionState { status; launchPermissionRequest(onResult) }`) — [PermissionStatus.kt](https://github.com/coderwise/libs-mobile/blob/main/permissions/src/commonMain/kotlin/com/coderwise/libs/permissions/PermissionStatus.kt), [LocationPermissionState.kt](https://github.com/coderwise/libs-mobile/blob/main/permissions/src/commonMain/kotlin/com/coderwise/libs/permissions/LocationPermissionState.kt)
  - **Android:** `rememberLauncherForActivityResult(RequestMultiplePermissions())` for FINE+COARSE. Granted means *any* granted, so approximate counts as granted. It re-reads status with `LifecycleResumeEffect` — [LocationPermissionState.android.kt](https://github.com/coderwise/libs-mobile/blob/main/permissions/src/androidMain/kotlin/com/coderwise/libs/permissions/LocationPermissionState.android.kt)
  - **iOS:** NotDetermined maps to `Denied(shouldShowRationale = true)` (the same inversion as Calf), and Denied/Restricted map to `Denied(false)`. A `CLLocationManager` delegate is kept by `remember` and attached in a `DisposableEffect` — [LocationPermissionState.ios.kt](https://github.com/coderwise/libs-mobile/blob/main/permissions/src/iosMain/kotlin/com/coderwise/libs/permissions/LocationPermissionState.ios.kt)
- **`io.github.popradiarpad:ensure-camera-permission`:**
  - **POM 1.0.0:** description "Kotlin Multiplatform library for opinionated camera permission handling with Compose Multiplatform UI", url and scm `github.com/PopradiArpad/ensure-camera-permission`, Apache-2.0, developer Árpád Poprádi (Arpad Popradi e.U.). Dependencies are Kotlin 2.2.21 and kermit 2.0.4. There is only one version (1.0.0, 2025-12-17) — [POM](https://repo1.maven.org/maven2/io/github/popradiarpad/ensure-camera-permission/1.0.0/ensure-camera-permission-1.0.0.pom), [maven-metadata.xml](https://repo1.maven.org/maven2/io/github/popradiarpad/ensure-camera-permission/maven-metadata.xml)
  - **Repo:** 0 stars, created 2025-12-10, release v1.0.0 on 2025-12-17, no activity since — [repo](https://github.com/PopradiArpad/ensure-camera-permission)
  - **API:** a single `@Composable EnsureCameraPermission(permissionRequestDialogTitle, rationale, rationaleAcceptedText, rationaleDeniedText, toSettingsText, cancelToSettingsText, whenPermissionNotGrantedBackground, whenPermissionGranted)`. It documents a "Two-Step Permission Flow": a rationale dialog before the first request (iOS) or after the first denial (Android), then a "To Settings" dialog when permanently blocked — [EnsureCameraPermission.kt](https://github.com/PopradiArpad/ensure-camera-permission/blob/master/library/src/commonMain/kotlin/com/popradiarpad/ensurecamerapermission/EnsureCameraPermission.kt)
  - **Android:** a linear section state machine (`ShowRationale → StartRequestPermissionByOs(startTime: TimeMark) → RequestPermissionByOs | ShowToSettingsDialog → PermissionDetermined`). It records a monotonic start time for the OS request, apparently so it can tell an instant system auto-deny from a user answer (the comparison itself was not read). It gets the Activity with `LocalLifecycleOwner.current as ComponentActivity` — [EnsureCameraPermission.android.kt](https://github.com/PopradiArpad/ensure-camera-permission/blob/master/library/src/androidMain/kotlin/com/popradiarpad/ensurecamerapermission/EnsureCameraPermission.android.kt)
  - **iOS:** rationale dialog, then `AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo)`, then `PermissionDetermined(granted)` — [DeterminePermission.kt](https://github.com/PopradiArpad/ensure-camera-permission/blob/master/library/src/iosMain/kotlin/com/popradiarpad/ensurecamerapermission/determinepermission/DeterminePermission.kt)

### Inferences
- All three are UI-first, single-purpose and Compose-bound. None offers a Compose-free core or a status richer than granted/denied. The useful idea is ensure-camera-permission's timing-based auto-deny detection, the same technique KMPermission uses (Q4).
- coderwise's iOS mapping (NotDetermined → `Denied(true)`) repeats Calf's semantic inversion. It is one more sign that the Accompanist two-state model does not fit iOS.

### Gaps
- `LocalLifecycleOwner.current as ComponentActivity` in ensure-camera-permission will throw in hosts where the lifecycle owner is not the Activity (e.g. Navigation back-stack entries). This is an inference from the cast, not tested.
- The exact auto-deny threshold in ensure-camera-permission was not read.

## Q3. Grant (brewkits) v3.0.0: iOS mappings and status enum

### Takeaway
- **Enum:** `GrantStatus { GRANTED, PARTIAL_GRANTED, DENIED, DENIED_ALWAYS, NOT_DETERMINED, BUSY }`.
- **Restricted:** every iOS handler folds `restricted` into `DENIED_ALWAYS`.
- **Partial access → `PARTIAL_GRANTED`:**
  - Photos `limited`;
  - Contacts `limited` (iOS 18);
  - Calendar write-only;
  - reduced-accuracy location;
  - "When In Use" for the LOCATION_ALWAYS grant.
- **Notifications:** `provisional` maps to `GRANTED`, but `ephemeral` falls through to `NOT_DETERMINED`.
- **A missing Info.plist key** returns `DENIED_ALWAYS` instead of crashing.
- **Waiting for the location prompt:** a `suspendCancellableCoroutine` is resumed by the delegate callback, ignoring `NotDetermined` callbacks. It has no timeout.

### Cited Findings
- **Enum and docs:**
  - `public enum class GrantStatus { GRANTED, PARTIAL_GRANTED, DENIED, DENIED_ALWAYS, NOT_DETERMINED, BUSY }`. PARTIAL_GRANTED is documented as Android 14+ "Select photos and videos" and iOS "Limited" Photo Library.
  - DENIED_ALWAYS on iOS means "User clicked 'Don't Allow'". NOT_DETERMINED means "never been requested in the current session/install". BUSY means "A permission request is already in progress for this identifier. Concurrent requests are blocked".
  - Source: [GrantStatus.kt @v3.0.0](https://github.com/brewkits/Grant/blob/v3.0.0/grant-core/src/commonMain/kotlin/dev/brewkits/grant/GrantStatus.kt)
- **Location (when in use):**
  - Mapping: `AuthorizedAlways`/`AuthorizedWhenInUse` give `GRANTED` if `accuracyAuthorization == FullAccuracy (0)`, otherwise `PARTIAL_GRANTED`. `Denied`/`Restricted` give `DENIED_ALWAYS`. `NotDetermined`/else give `NOT_DETERMINED`.
  - It checks `NSLocationWhenInUseUsageDescription` first and returns `DENIED_ALWAYS` if it is missing.
  - Source: [LocationPermissionHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-location/src/iosMain/kotlin/dev/brewkits/grant/handlers/LocationPermissionHandler.kt)
- **Location (always):** `AuthorizedAlways` gives `GRANTED`, `AuthorizedWhenInUse` gives **`PARTIAL_GRANTED`**, and `Denied`/`Restricted` give `DENIED_ALWAYS`. It requires `NSLocationAlwaysAndWhenInUseUsageDescription` — [LocationAlwaysPermissionHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-location-always/src/iosMain/kotlin/dev/brewkits/grant/handlers/LocationAlwaysPermissionHandler.kt)
- **Precise location (separate handler):** `LocationTemporaryFullAccuracyHandler(purposeKey)` checks `NSLocationTemporaryFullAccuracyUsageDescriptionKey` and calls `requestTemporaryFullAccuracyAuthorizationWithPurposeKey`. It returns GRANTED for full accuracy, DENIED for reduced, and DENIED_ALWAYS when location itself is not authorized — [LocationTemporaryFullAccuracyHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-location/src/iosMain/kotlin/dev/brewkits/grant/handlers/LocationTemporaryFullAccuracyHandler.kt)
- **How it waits for the location callback (`LocationManagerDelegate`):**
  - `requestWhenInUseAuthorization()` is a `suspendCancellableCoroutine`. It resumes immediately if the current status is not NotDetermined, or if `locationServicesEnabled()` is false. Otherwise it calls `manager.requestWhenInUseAuthorization()` and stores the continuation.
  - Both `locationManagerDidChangeAuthorization` (iOS 14+) and the legacy `didChangeAuthorizationStatus` ignore `NotDetermined` callbacks. Both null out the continuation *before* resuming: "FIX C3 — Double-resume prevention: On iOS 14+, both … are called".
  - It resumes on the main thread through `mainContinuation`, and `invokeOnCancellation` cleans up and breaks the delegate retain cycle.
  - There is no timeout on the location request.
  - Source: [LocationManagerDelegate.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-location/src/iosMain/kotlin/dev/brewkits/grant/delegates/LocationManagerDelegate.kt)
- **Photos:**
  - Uses `PHPhotoLibrary.authorizationStatusForAccessLevel(accessLevel)` on iOS 14+ (default `PHAccessLevelReadWrite`, key `NSPhotoLibraryUsageDescription`).
  - Mapping: `Authorized` → GRANTED, **`Limited` → PARTIAL_GRANTED**, `Denied`/`Restricted` → DENIED_ALWAYS, `NotDetermined` → NOT_DETERMINED. After a request, a NotDetermined result maps to DENIED.
  - Source: [PhotoPermissionHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-gallery/src/iosMain/kotlin/dev/brewkits/grant/handlers/PhotoPermissionHandler.kt)
- **Contacts:** `CNAuthorizationStatusAuthorized` → GRANTED, **`CNAuthorizationStatusLimited` → PARTIAL_GRANTED**, `Denied`/`Restricted` → DENIED_ALWAYS. After a request it re-reads status — [ContactsPermissionHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-contacts/src/iosMain/kotlin/dev/brewkits/grant/handlers/ContactsPermissionHandler.kt)
- **Calendar:** `Authorized` (iOS < 17) and `FullAccess` (raw value 3) → GRANTED, **`WriteOnly` (raw value 4) → PARTIAL_GRANTED**, `Denied`/`Restricted` → DENIED_ALWAYS. Any of the three calendar Info.plist keys is accepted. Note that it still calls the deprecated `requestAccessToEntityType` — [CalendarPermissionHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-calendar/src/iosMain/kotlin/dev/brewkits/grant/handlers/CalendarPermissionHandler.kt)
- **Notifications:**
  - The synchronous `checkStatus()` is `@Deprecated(level = ERROR)` and returns NOT_DETERMINED; `checkStatusAsync()` reads `getNotificationSettings` with a **5 s timeout**. `request()` asks for Alert|Badge|Sound (no provisional option) with a **60 s timeout**, and returns NOT_DETERMINED on timeout.
  - Mapping: `Authorized`, **`Provisional` → GRANTED**; `Denied` → DENIED_ALWAYS; `NotDetermined` → NOT_DETERMINED; **else (which includes `Ephemeral`) → NOT_DETERMINED**.
  - Source: [NotificationPermissionHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-core/src/iosMain/kotlin/dev/brewkits/grant/handlers/NotificationPermissionHandler.kt)
- **Camera and microphone:** `AVAuthorizationStatusAuthorized` → GRANTED, `Denied`/`Restricted` → DENIED_ALWAYS. A refused request maps straight to DENIED_ALWAYS — [AVPermissionHandler.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-camera/src/iosMain/kotlin/dev/brewkits/grant/handlers/AVPermissionHandler.kt)
- **Concurrency and caching:** `PlatformGrantDelegate.ios` keeps a per-identifier `ReentrantMutex` for `request` and a status cache. `checkStatus` deliberately does *not* take the request mutex, because a pending system dialog would block it. Handlers for optional modules come from `IosPermissionHandlerRegistry`; if the module was not initialized, debug builds fail fast with a message such as "dev.brewkits:grant-location … GrantLocation.initialize()" — [PlatformGrantDelegate.ios.kt](https://github.com/brewkits/Grant/blob/v3.0.0/grant-core/src/iosMain/kotlin/dev/brewkits/grant/impl/PlatformGrantDelegate.ios.kt)

### Inferences
- Grant never returns plain `DENIED` from an iOS status check. iOS denial is always `DENIED_ALWAYS`, which is correct for iOS because a denied permission cannot be re-prompted. `restricted` (parental controls or MDM, where Settings cannot fix it) is indistinguishable from a user denial, so a "go to Settings" CTA is wrong for restricted users.
- Treating `ephemeral` (App Clips) as `NOT_DETERMINED` is a latent bug: a request would not show a prompt.
- `PARTIAL_GRANTED` carries several meanings (limited photos, limited contacts, write-only calendar, reduced accuracy, While-Using for Always) without saying which one. PermPilot's `Limited(reason)` is more expressive.
- The location wait has no timeout and no app-activity signal. If iOS shows no prompt (e.g. an "Always" upgrade already shown once), the coroutine can hang until cancelled for the always case. KMPermission handles this (Q4). The `LocationAlwaysManagerDelegate` body was not read.

### Gaps
- `LocationAlwaysManagerDelegate` (how Grant waits for the "Always" upgrade, which iOS may not show) was not read, so whether the Always request can hang is unconfirmed.
- The Motion, Bluetooth and Tracking handlers were not read.

## Q4. KMPermission (Ahmadhussain0335) v0.3.0: Android permanently-denied, Activity, iOS mapping

### Takeaway
KMPermission detects "permanently denied" with a **persisted per-permission history in SharedPreferences** plus a **timing heuristic**.
- The history stores `requested`, `rationaleSeen` and `autoDenied`.
- The timing heuristic treats a result in under 500 ms as a system auto-deny.
- It gets the Activity by **explicit binding**: `PermissionManager(activity)` registers a `RequestMultiplePermissions` launcher directly on `activity.activityResultRegistry`, so it works after `STARTED`, and unbinds on destroy.

On iOS, `restricted` → `Restricted`, `limited` (photos and contacts) and write-only calendar and reduced accuracy → `Limited`, and notification `provisional`/`ephemeral` → `Granted`. Its location request waits on app-activity signals, so it does not hang when no prompt appears.

### Cited Findings
- **Decision rules (`AndroidStatusRules`, pure and host-testable):**
  - `status = granted → Granted; canShowRationale → Denied; history.rationaleSeen || history.autoDenied → PermanentlyDenied; !history.requested → NotDetermined; else → Denied`.
  - `AUTO_DENY_THRESHOLD_MS = 500L`: "A result faster than this cannot have come from a person answering a dialog, so the system refused without showing one". After a request, `autoDenied = answeredInstantly && !canShowRationale`.
  - Background location: raw rationale counts only if the permission was requested before, because "Android returns `true` before it has ever been requested".
  - A grant resets the history.
  - Source: [AndroidStatusRules.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/androidMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/AndroidStatusRules.kt)
- **Rationale is read after the result, not before:**
  - `PermissionStatusResolver.resolveAfterRequest` reads `shouldShowRequestPermissionRationale` after the result and merges it into the history (`rationaleSeen` stays sticky).
  - Status checks outside a request also record `rationaleSeen` (the `observed` rule).
  - Notifications below API 33 map to `areNotificationsEnabled() ? Granted : PermanentlyDenied`. Partial grants (e.g. `READ_MEDIA_VISUAL_USER_SELECTED`, coarse-only) map to `Limited`.
  - Source: [PermissionStatusResolver.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/androidMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/PermissionStatusResolver.kt)
- **Persisted flags:** SharedPreferences `"com.kmp.permission.requested_permissions"` with `.requested`, `.rationale_seen` and `.auto_denied` per permission, updated under a lock. The KDoc warns: "Host apps that back up SharedPreferences should exclude [PREFS_NAME]: restored history on a new device … would mark them as permanently denied" — [RequestedPermissionsStore.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/androidMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/RequestedPermissionsStore.kt)
- **Activity strategy:**
  - `PermissionManager(activity: ComponentActivity, scope = activity.lifecycleScope)` calls `controller.attach(activity)`. That registers `activityResultRegistry.register(key, RequestMultiplePermissions())` "rather than through the `registerForActivityResult` convenience wrapper, deliberately: that wrapper refuses to register once the Activity is past `STARTED`".
  - On `ON_DESTROY` it cancels the pending continuation and unregisters the launcher. Without an attached Activity, every operation throws `ManagerNotAttached`.
  - A process-wide `requestMutex` serializes requests.
  - Background location is requested as a separate second step after foreground location.
  - "A request still waiting for the user when the Activity is destroyed is cancelled", so it does **not** survive configuration change or process death.
  - Sources: [PermissionController.android.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/androidMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/PermissionController.android.kt), [PermissionManager.android.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/androidMain/kotlin/io/github/ahmadhussain0335/kmppermission/PermissionManager.android.kt)
- **iOS mappings:**
  - Camera/mic: `AVAuthorizationStatusRestricted → Restricted`, `Denied → PermanentlyDenied` — [AvMediaPermissionHandler.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/iosMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/AvMediaPermissionHandler.kt)
  - Photos: `PHAuthorizationStatusLimited → Limited`, `Restricted → Restricted` — [PhotosPermissionHandler.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/iosMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/PhotosPermissionHandler.kt)
  - Contacts: `CNAuthorizationStatusLimited → Limited` — [ContactsPermissionHandler.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/iosMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/ContactsPermissionHandler.kt)
  - Calendar: `FullAccess → Granted`, `WriteOnly → Limited` — [CalendarPermissionHandler.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/iosMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/CalendarPermissionHandler.kt)
  - Notifications: `UNAuthorizationStatusAuthorized, Provisional, Ephemeral → Granted`, `Denied → PermanentlyDenied` — [NotificationsPermissionHandler.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/iosMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/NotificationsPermissionHandler.kt)
  - Location: `Restricted → Restricted`, `Denied → PermanentlyDenied`, `Always/WhenInUse → Granted`, downgraded to `Limited` when `accuracyAuthorization == ReducedAccuracy` — [LocationPermissionHandler.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/iosMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/LocationPermissionHandler.kt)
- **iOS location wait:**
  - There is one shared `CLLocationManager` and delegate for all location handlers. "Always" is requested only from `AuthorizedWhenInUse` ("from any other state iOS shows nothing and never calls the delegate").
  - `awaitPromptOutcome` combines delegate callbacks with app-activity signals. `WillResignActive` means the prompt was shown and `DidBecomeActive` means it was dismissed.
  - It waits `PROMPT_APPEAR_TIMEOUT` for a prompt to appear (otherwise it returns), and `AUTHORIZATION_SETTLE_TIMEOUT` after dismissal for a trailing delegate callback.
  - The KDoc explains: "the 'Always' upgrade prompt is shown at most once per install, keeping 'While Using' leaves the status unchanged, and with Location Services off no prompt appears at all".
  - It ignores the initial callback that iOS 14+ fires when the delegate is set.
  - Source: [LocationPermissionHandler.kt](https://github.com/Ahmadhussain0335/KMPermission/blob/v0.3.0/kmppermission-core/src/iosMain/kotlin/io/github/ahmadhussain0335/kmppermission/internal/LocationPermissionHandler.kt)

### Inferences
- KMPermission's Android approach is a refinement of the "persisted asked-flag + rationale" strategy (Expo, Grant). It adds a sticky `rationaleSeen` flag and a timing-based auto-deny flag. It handles the "dismissed dialog vs permanent denial" case better than plain rationale, but inherits that strategy's staleness: backup and restore, "Ask every time", and auto-reset. The library documents the backup risk itself.
- Its iOS location `awaitPromptOutcome` is the most robust "wait for the prompt" implementation seen in the KMP space. It directly addresses the hang class behind moko #177 and Flutter #1457.
- Folding notification `provisional`/`ephemeral` into `Granted` loses information a UI may want (provisional delivers quietly).

### Gaps
- The values of `PROMPT_APPEAR_TIMEOUT` and `AUTHORIZATION_SETTLE_TIMEOUT` were not extracted.
- There is no evidence about real-world behaviour; the library has 2 stars and no dependents on klibs.

## Q5. Calf `calf-permissions`: full permission list per platform, and notifications below API 33

### Takeaway
Calf defines **30 `Permission` objects across 11 modules**. On Android, each maps to one manifest string with an optional SDK range. Outside that range, or with no mapping at all, **status is `Granted`**, so `Notification` below API 33 and `RemoteNotification` on any API level always report Granted, and `areNotificationsEnabled()` is never consulted. On iOS, several permissions are hard-wired to `GrantedPermissionHelper` or `NotGrantedPermissionHelper`. iOS photo `limited` maps to `Denied(true)`.

### Cited Findings
- **Mechanism:**
  - Each permission is an `internal object PermissionX : Permission("X")` that self-registers through `expect fun registerXPermission(...)`.
  - Android: `AndroidPermissionRegistry.register(permission, AndroidPermissionMapping(permissionString, minSdkVersion = 0, maxSdkVersion = Int.MAX_VALUE, alwaysGranted = false))`.
  - iOS: `PermissionDelegateRegistry.register(permission) { Helper() }`.
  - Sources: [AndroidPermissionRegistry.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/AndroidPermissionRegistry.kt), [NotificationPermissions.ios.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/notifications/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/NotificationPermissions.ios.kt)
- **Full list (common name → Android manifest permission [SDK range] → iOS helper):**
  - **location:**
    - FineLocation → `ACCESS_FINE_LOCATION` → LocationPermissionHelper.
    - CoarseLocation → `ACCESS_COARSE_LOCATION` → LocationPermissionHelper (the same helper, so iOS cannot tell them apart).
  - **background-location:** BackgroundLocation → `ACCESS_BACKGROUND_LOCATION` [29+] → BackgroundLocationPermissionHelper.
  - **bluetooth:**
    - BluetoothLe → `BLUETOOTH` (no SDK range).
    - BluetoothScan → `BLUETOOTH_SCAN` [31+].
    - BluetoothConnect → `BLUETOOTH_CONNECT` [31+].
    - BluetoothAdvertise → `BLUETOOTH_ADVERTISE` [31+].
    - All four use BluetoothPermissionHelper on iOS.
  - **calendar:** ReadCalendar → `READ_CALENDAR`; WriteCalendar → `WRITE_CALENDAR`. Both use CalendarPermissionHelper.
  - **camera:** Camera → `CAMERA` → AVCameraPermissionHelper(AVMediaTypeVideo).
  - **contacts:** ReadContacts → `READ_CONTACTS`; WriteContacts → `WRITE_CONTACTS`. Both use ContactPermissionHelper.
  - **gallery:**
    - Gallery → `READ_EXTERNAL_STORAGE` [≤32].
    - ReadImage → `READ_MEDIA_IMAGES` [33+].
    - ReadVideo → `READ_MEDIA_VIDEO` [33+].
    - All three use GalleryPermissionHelper. `READ_MEDIA_VISUAL_USER_SELECTED` is not mapped.
  - **microphone:** RecordAudio → `RECORD_AUDIO` → AVMicrophonePermissionHelper.
  - **notifications:**
    - Notification → `POST_NOTIFICATIONS` [33+] → LocalNotificationPermissionHelper.
    - RemoteNotification → **no Android mapping** (empty `register` body) → RemoteNotificationPermissionHelper.
  - **wifi:**
    - WifiAccessState → `ACCESS_WIFI_STATE`.
    - WifiChangeState → `CHANGE_WIFI_STATE`.
    - WifiNearbyDevices → `NEARBY_WIFI_DEVICES` [33+].
    - All three use WifiPermissionHelper.
  - **core (always included):**
    - ReadStorage → `READ_EXTERNAL_STORAGE` [≤32]; WriteStorage → `WRITE_EXTERNAL_STORAGE` [≤28]; ReadAudio → `READ_MEDIA_AUDIO` [33+]; Call → `CALL_PHONE`. All four map to **GrantedPermissionHelper** on iOS.
    - ReadSms → `READ_SMS`, ReceiveSms → `RECEIVE_SMS`: **NotGrantedPermissionHelper** on iOS.
    - SendSms → `SEND_SMS`: **GrantedPermissionHelper** on iOS.
  - Sources: the `*Permissions.kt` / `*.android.kt` / `*.ios.kt` files under [calf-permissions/](https://github.com/MohamedRejeb/Calf/tree/main/calf-permissions), e.g. [GalleryPermissions.android.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/gallery/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/GalleryPermissions.android.kt), [StoragePermissions.android.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/StoragePermissions.android.kt), [SmsPermissions.ios.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/SmsPermissions.ios.kt), [NotificationPermissions.android.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/notifications/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/NotificationPermissions.android.kt)
- **Out-of-range SDK means Granted (the notification behaviour below API 33):** `Permission.toAndroidPermission()` returns `""` when there is no mapping or `SDK_INT !in minSdkVersion..maxSdkVersion`. `getPermissionStatus()` then returns `PermissionStatus.Granted` when `androidPermission.isEmpty() || permission.isAlwaysGranted()`, and `launchPermissionRequest()` skips the launcher. No `NotificationManagerCompat.areNotificationsEnabled()` call exists. `openAppSettings` uses `ACTION_APP_NOTIFICATION_SETTINGS` only for `Notification` on 33+ — [PermissionsUtil.android.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/PermissionsUtil.android.kt), [MutablePermissionState.android.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/core/src/androidMain/kotlin/com/mohamedrejeb/calf/permissions/MutablePermissionState.android.kt)
- **iOS notification mapping:** `UNAuthorizationStatusAuthorized, Provisional, Ephemeral → Granted`; `NotDetermined → Denied(shouldShowRationale = false)`; `Denied`/else → `Denied(true)`. This is the same for the Local and Remote helpers — [LocalNotificationPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/notifications/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/LocalNotificationPermissionHelper.kt)
- **iOS gallery mapping:** reads the legacy `PHPhotoLibrary.authorizationStatus()`. `Authorized → Granted`, `NotDetermined → Denied(false)`, `Denied`/**else (which includes `Limited` and `Restricted`) → `Denied(true)`**. The request result is `it == PHAuthorizationStatusAuthorized` — [GalleryPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/HEAD/calf-permissions/gallery/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/GalleryPermissionHelper.kt)

### Inferences
- The "no mapping means Granted" rule explains Calf issues #168 ("Notification Permission on Android 12 and below") and #191 ("RemoteNotification PermissionStatus is always Granted for Android"), cited in `kmp_libraries.md`. The behaviour is by design, not a bug in one helper.
- Calf's iOS fallbacks (`GrantedPermissionHelper` for storage and call, `NotGrantedPermissionHelper` for SMS read and receive) show the "not applicable on this platform" case collapsed into Granted or Denied. That is the `Unavailable`/`NotApplicable` state that RN models and Calf lacks.
- Because the legacy photo API is used, `Limited` may surface as Authorized or as `Denied(true)` depending on iOS behaviour. Either way there is no limited state, which matches open Calf feedback about photos.

### Gaps
- The Bluetooth, Wi-Fi and Calendar iOS helper mappings were not read.
- Whether `PHPhotoLibrary.authorizationStatus()` (legacy) returns `.limited` or `.authorized` for limited users on current iOS was not re-verified against Apple docs in this session.

## Q6. Sentinel and kPermissions (the-best-is-best): API shape and status model

### Takeaway
Sentinel is a thin, Compose-only facade with a 4-state model. Its Android "permanently denied" check is stateless (rationale after request), and on iOS its location and Bluetooth requests return immediately without waiting. kPermissions is modular and wraps Accompanist on Android. Its 5-state model adds `Unavailable` (service off) and `NotDeclared` (missing manifest entry). It infers `DeniedPermanently` from an in-memory "already requested in this composition" flag, and it has no license.

### Cited Findings
- **Sentinel (sitharaj88/sentinel-kmp, v1.0.0, 2026-01-02):**
  - **API:** `interface Sentinel { suspend fun check(PermissionType): PermissionStatus; suspend fun request(PermissionType): PermissionStatus; fun observe(PermissionType): Flow<PermissionStatus>; fun openSettings() }`, obtained through `@Composable expect fun rememberSentinel()`. `enum PermissionType { CAMERA, GALLERY, LOCATION_WHEN_IN_USE, LOCATION_ALWAYS, NOTIFICATIONS, BLUETOOTH, MICROPHONE, CONTACTS }`. `sealed class PermissionStatus { Granted; NotDetermined; Denied(shouldShowRationale); PermanentlyDenied }` — [Sentinel.kt](https://github.com/sitharaj88/sentinel-kmp/blob/HEAD/sentinel/src/commonMain/kotlin/in/sitharaj/sentinel/Sentinel.kt), [PermissionType.kt](https://github.com/sitharaj88/sentinel-kmp/blob/HEAD/sentinel/src/commonMain/kotlin/in/sitharaj/sentinel/PermissionType.kt)
  - **Android:**
    - Uses `rememberLauncherForActivityResult(RequestMultiplePermissions())`, with results passed through a `Channel`.
    - `check()` returns `Denied(rationale)`, never NotDetermined or PermanentlyDenied. `request()` returns `PermanentlyDenied` when the post-result rationale is false.
    - `observe()` seeds `NotDetermined` for any ungranted permission, and on `ON_RESUME` resets ungranted entries to `Denied(false)`.
    - NOTIFICATIONS below 33 returns `null`, so it reports Granted. BLUETOOTH maps to `BLUETOOTH_SCAN` only on 31+, and LOCATION_WHEN_IN_USE to FINE only.
    - Source: [Sentinel.android.kt](https://github.com/sitharaj88/sentinel-kmp/blob/HEAD/sentinel/src/androidMain/kotlin/in/sitharaj/sentinel/Sentinel.android.kt)
  - **iOS:**
    - `Restricted` is folded into PermanentlyDenied for camera, mic, contacts and location; photo `Limited` maps to Granted; notification `Provisional`/`Ephemeral` map to Granted.
    - `requestLocationWhenInUse()` and `requestLocationAlways()` call the CLLocationManager request and **immediately return `NotDetermined`**.
    - Bluetooth reads `CBCentralManager().state` (`PoweredOn → Granted`, `Unauthorized → PermanentlyDenied`), and its "request" just instantiates `CBCentralManager()` and returns NotDetermined.
    - Uses the deprecated `CLLocationManager.authorizationStatus()` class method.
    - Source: [Sentinel.ios.kt](https://github.com/sitharaj88/sentinel-kmp/blob/HEAD/sentinel/src/iosMain/kotlin/in/sitharaj/sentinel/Sentinel.ios.kt)
- **kPermissions (the-best-is-best/kPermissions; 2 stars; last push 2026-03-07; no license declared on GitHub; latest tags not published as GitHub releases):**
  - **Modules:** `kPermissionsApi`, `kPermissionsCore`, `kPermissionsCMP`, and per-permission modules for Bluetooth, Camera, Gallery, Notification, ReadAudio, ReadVideo, Storage, LocationAlways and LocationChecker, plus CMP extensions for Bluetooth, LocationWhenInUse and LocationAlways — [repo tree](https://github.com/the-best-is-best/kPermissions)
  - **Status model:** `sealed interface PermissionStatus { Granted; Denied; DeniedPermanently; Unavailable; NotDeclared }`, plus `PermissionState { permission; status; launchPermissionRequest(); openAppSettings(); suspend refreshStatus() }` and `MultiPermissionState` with `allPermissionsGranted()` / `anyPermissionDeniedPermanently()` and similar helpers — [PermissionStatus.kt](https://github.com/the-best-is-best/kPermissions/blob/HEAD/kPermissionsApi/src/commonMain/kotlin/io/github/kPermissions_api/PermissionStatus.kt)
  - **`Permission`:** `expect interface Permission { name; minSdk; maxSdk; suspend isServiceAvailable(); setMainAndMaxSdk() }`. The Android actual adds `androidPermissionName`, and an SDK out of range means Granted. The iOS actual adds `permissionRequest` and `suspend getPermissionStatus()` — [Permission.kt (android)](https://github.com/the-best-is-best/kPermissions/blob/HEAD/kPermissionsApi/src/androidMain/kotlin/io/github/kPermissions_api/Permission.kt), [Permission.kt (ios)](https://github.com/the-best-is-best/kPermissions/blob/HEAD/kPermissionsApi/src/iosMain/kotlin/io/github/kPermissions_api/Permission.kt)
  - **Android Compose:**
    - Wraps Accompanist `rememberPermissionState(androidPermission)`.
    - `NotDeclared` comes from a `PackageManager.GET_PERMISSIONS` manifest check, and `Unavailable` from a granted permission whose `isServiceAvailable()` is false.
    - `Denied(false)` becomes `DeniedPermanently` only when `!shouldRequest`. `shouldRequest` is a `remember { mutableStateOf(true) }` flag set to false after the first launch, so the "already asked" memory is per-composition and in memory.
    - Compose preview returns a Granted stub.
    - Sources: [RememberPermissionState.android.kt](https://github.com/the-best-is-best/kPermissions/blob/HEAD/kPermissionsCMP/src/androidMain/kotlin/io/github/kpermissions_cmp/RememberPermissionState.android.kt), [RememberPermissionState.kt](https://github.com/the-best-is-best/kPermissions/blob/HEAD/kPermissionsCMP/src/commonMain/kotlin/io/github/kpermissions_cmp/RememberPermissionState.kt)

### Inferences
- Sentinel's fire-and-forget iOS location and Bluetooth requests make `request()` meaningless for those types. Callers must `observe()` instead, and `observe` is not wired to a CLLocationManager delegate. It is not a usable reference beyond its type signatures.
- kPermissions' `NotDeclared` and `Unavailable` states are worth copying conceptually. They match PermPilot's `ConfigurationError` and RN's `UNAVAILABLE`. Its permanently-denied inference resets on every recomposition scope or process restart.

### Gaps
- The kPermissions iOS `IOSPermissionManager` and the per-module iOS implementations were not read, so its iOS restricted, limited and provisional mapping is unknown.
- Whether klibs' "3.0.0 (Mar 2026)" for kPermissions corresponds to a git tag could not be confirmed (no GitHub releases).

## Q7. Official or semi-official efforts (JetBrains, androidx)

### Takeaway
As of 2026-12-10, neither JetBrains nor Google ships or tracks a cross-platform runtime-permission API:
- JetBrains YouTrack (CMP, KT, KMT projects) has no feature request or design issue for a Compose Multiplatform permission API.
- The only CMP "permission" issues are about desktop packaging or macOS JVM location.
- androidx publishes no permission artifact and no KMP variant of `androidx.activity`.
- Accompanist Permissions (Android-only) remains the closest Google artifact, as covered in `kmp_libraries.md`.

### Cited Findings
- **YouTrack project CMP, query "permission"/"permissions" (REST API, 40 results each):**
  - The only permission-related titles are CMP-5213 "Executable Permissions aren't transferring to packaged resources" (2021, resolved), CMP-3815 "Permission adaptation for installing and uninstalling programs in Windows 10" (resolved), **CMP-4441 "jvm/macos could not request location permission"** (2024-03-07, open) and CMP-4712 "Targeting Desktop MacOS using JVM-based libraries … crash … with permissions error" (open).
  - The remaining hits are unrelated (WebView, keepScreenOn, mediaQuery).
  - No issue proposes a runtime-permission API.
  - Source: [YouTrack API query](https://youtrack.jetbrains.com/api/issues?query=project:%20CMP%20permission&fields=idReadable,summary,created,resolved)
- **YouTrack KT ("runtime permission") and KMT ("permission"):** no relevant hit. The only related one is KMT-1287 "Add INTERNET permission by default to Android target in Kotlin Multiplatform Wizard" (2024, resolved) — [YouTrack KMT query](https://youtrack.jetbrains.com/api/issues?query=project:%20KMT%20permission&fields=idReadable,summary,created,resolved)
- **GitHub JetBrains/compose-multiplatform issues:** a search for "permission" returns only the GitHub mirrors of the same four desktop or packaging issues (#4441, #1330, #3815, #4712), all closed on GitHub after the move to YouTrack — [GitHub issue search](https://github.com/JetBrains/compose-multiplatform/issues?q=permission)
- **Compose Multiplatform release notes:** the "What's new in Compose Multiplatform" pages for 1.12 and 1.13 do not mention a permissions API (per web search) — [What's new 1.13](https://kotlinlang.org/docs/multiplatform/whats-new-compose-113.html), [What's new 1.12](https://kotlinlang.org/docs/multiplatform/whats-new-compose-112.html)
- **Google Maven (androidx):**
  - `master-index.xml` has no group containing "permission".
  - The `androidx.activity` group index lists only `activity`, `activity-compose` and `activity-ktx`, with no `-iosarm64` or other KMP variants.
  - Google's KMP page lists KMP-ready Jetpack libraries such as lifecycle and datastore, but no permission module.
  - Sources: [master-index.xml](https://dl.google.com/android/maven2/master-index.xml), [androidx.activity group-index](https://dl.google.com/android/maven2/androidx/activity/group-index.xml), [developer.android.com/kmp](https://developer.android.com/kmp)
- **klibs.io:** the JetBrains-run index ("The official search for Kotlin Multiplatform libraries") lists only community projects for "permission". moko-permissions ranks first — [klibs.io](https://klibs.io/?query=permission)
- **`tech.kotlinlang:permission`:** despite the group name, this is reyazoct/Kmm-Permissions (already covered), not a JetBrains artifact — [Sonatype listing](https://central.sonatype.com/artifact/tech.kotlinlang/permission), [klibs Kmm-Permissions](https://klibs.io/project/reyazoct/Kmm-Permissions)

### Inferences
- There is no upstream primitive to align with or to wait for. A kmp-permission library has to own both the Android `ActivityResultRegistry` integration and the iOS framework calls, as every community library does. The `tech.kotlinlang` group name could mislead users into thinking it is official; documentation should not imply official status for any third-party artifact.

### Gaps
- Google's androidx issue tracker (issuetracker.google.com) is not queryable without authentication, so an internal or planned androidx KMP permission effort cannot be ruled out. The finding is "nothing published or publicly tracked".
- The YouTrack queries return at most 40 results per query, sorted by relevance. A differently worded CMP feature request ("runtime access", "authorization") could have been missed.
