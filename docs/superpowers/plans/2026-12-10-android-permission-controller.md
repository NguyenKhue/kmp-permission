# Android PermissionController and Per-Permission Modules Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the placeholder `Permission` enum with an open `Permission` interface, add a real Android `PermissionController` that infers all seven statuses, and ship camera, microphone, notifications and location as one Gradle module each.

**Architecture:** `permission-core` gets the identity types (`Permission`, `PermissionHandler`, `@PermissionModuleApi`), the Android hook `AndroidPermissionHandler`, and an internal `AndroidPermissionController` that runs the status rules from the spec on top of the existing `PermissionRequester`. Each permission module defines a plain `object` in `commonMain` whose handler comes from `internal expect fun`, with a real Android actual and an empty iOS actual.

**Tech Stack:** Kotlin 2.5.0 Multiplatform, AGP 9.5.3 `com.android.kotlin.multiplatform.library`, `androidx.activity` 1.13.0, `androidx.core` 1.18.0, Robolectric 4.18.1, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-10-android-permission-controller-design.md`

## Global Constraints

- `explicitApi()` in every library module; app code must not reach `handler` or the handler interfaces without opting in to `@PermissionModuleApi` (`@RequiresOptIn(level = RequiresOptIn.Level.ERROR)`).
- No `expect`/`actual` classes or objects anywhere; only `internal expect fun`.
- `permission-core` stays Compose-free.
- Status order in `status()`: Unavailable → Restricted → granted/limited → no runtime dialog on this API → rationale → "asked" flag → NotDetermined.
- A first-time "not granted + rationale false before and after" result is `NotDetermined` and never sets the flag.
- `request()` launches for every status except `Granted`, `Unavailable`, `Restricted` and an empty `requestedPermissions`; it launches even when the status is `PermanentlyDenied`.
- Flag store: `SharedPreferences` named `dev.lowtide.permission`, boolean per `flagKey`; flag keys `camera`, `microphone`, `notifications`, `location`.
- Missing manifest declaration → `IllegalStateException` naming the permission.
- Modules: `permission-camera`, `permission-microphone`, `permission-notifications`, `permission-location`; packages `dev.lowtide.permission.camera` etc.; Android namespaces the same; `maven-publish` applied like core.
- Robolectric tests: `@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [35])` unless a test pins another SDK; answer dialogs through `Activity.dispatchRequestPermissionsResult` (see `PermissionRequesterTest.answer`).
- Light verification (skeleton stage): module-scoped host tests per task, one `./gradlew build` at the end, no emulator.

## Review Focus

- A request returns `null` from the requester (no foreground Activity) for a never-asked permission → status stays `NotDetermined` and the flag is not written → Task 1 test `null_result_writes_no_flag`.
- Location: FINE user-fixed while COARSE granted → `Limited(ApproximateLocation)`, never `PermanentlyDenied` → Task 2 test `coarse_only_is_limited_even_when_fine_is_blocked`.
- A `Permission` whose handler is not an `AndroidPermissionHandler` → clear `IllegalStateException`, not a `ClassCastException` → Task 1 test `foreign_handler_throws`.
- `status()` with no started Activity (rationale unreadable) on a once-denied permission → `PermanentlyDenied`, not a crash → Task 1 test `status_without_activity_reads_rationale_as_false`.
- Notifications on API 33+ with the permission granted but notifications turned off in app settings → not `Granted` → Task 2 test `notifications_off_in_settings_is_not_granted`.

---

### Task 1: Core identity, Android hook, controller, install

**Files:**
- Delete: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/Permission.kt` (enum) and replace with:
- Create: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/Permission.kt` (`Permission`, `PermissionHandler`)
- Create: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/PermissionModuleApi.kt`
- Create: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/AndroidPermissionHandler.kt`
- Create: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/AndroidPermissionController.kt`
- Create: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/AskedFlags.kt`
- Create: `permission-core/src/iosMain/kotlin/dev/lowtide/permission/IosPermissionHandler.kt`
- Modify: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/PermissionsAndroid.kt` (install returns the controller; add `controller`)
- Modify: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/PermissionStatus.kt` (KDoc of `Restricted`, `NotDetermined` per spec "Tài liệu công khai")
- Modify: `permission-core/build.gradle.kts` (all source sets opt in to `dev.lowtide.permission.PermissionModuleApi`)
- Test: `permission-core/src/androidHostTest/kotlin/dev/lowtide/permission/AndroidPermissionControllerTest.kt`
- Modify: `permission-core/src/androidHostTest/kotlin/dev/lowtide/permission/PermissionsAndroidTest.kt`

**Interfaces:**
- Consumes: `PermissionRequester.request(permissions: Array<String>): Map<String, Boolean>?`, `ActivityTracker.top(): Activity?` (existing).
- Produces:
  - `public interface Permission { @PermissionModuleApi public val handler: PermissionHandler }`
  - `public interface PermissionHandler`
  - `@RequiresOptIn(level = RequiresOptIn.Level.ERROR) @Retention(AnnotationRetention.BINARY) public annotation class PermissionModuleApi`
  - androidMain `@PermissionModuleApi public interface AndroidPermissionHandler : PermissionHandler` with `val flagKey: String`, `fun requestedPermissions(sdkInt: Int): List<String>`, `fun isAvailable(context: Context): Boolean = true`, `fun isRestricted(context: Context): Boolean = false`, `fun grantedStatus(context: Context): PermissionStatus?`
  - iosMain `@PermissionModuleApi public interface IosPermissionHandler : PermissionHandler` (empty)
  - `internal class AndroidPermissionController(context: Context, tracker: ActivityTracker, requester: PermissionRequester, flags: AskedFlags, sdkInt: Int = Build.VERSION.SDK_INT) : PermissionController`
  - `internal class AskedFlags(context: Context)` with `fun isSet(key: String): Boolean`, `fun set(key: String)`
  - `public fun PermissionsAndroid.install(application: Application): PermissionController`; `public val PermissionsAndroid.controller: PermissionController` (throws `IllegalStateException("PermissionsAndroid.install was not called")`)

- [ ] **Step 1: Write the failing tests** in `AndroidPermissionControllerTest`, using a test `object TestHandler : AndroidPermissionHandler` (flagKey `"test"`, requests `[CAMERA]`, availability/restriction switchable, `grantedStatus` = `Granted` when CAMERA granted) and a `TestPermission : Permission`. Rationale is set with `shadowOf(application.packageManager).setShouldShowRequestPermissionRationale(CAMERA, b)`; grants with `shadowOf(application).grantPermissions/denyPermissions`.
  - `unavailable_wins_over_everything` → `Unavailable` even when granted.
  - `restricted_wins_over_granted` → `Restricted`.
  - `granted_reads_granted`.
  - `no_runtime_dialog_reads_permanently_denied` (handler returning `[]`) → `PermanentlyDenied`; `request` does not launch.
  - `rationale_reads_denied`; `flag_without_rationale_reads_permanently_denied`; `fresh_reads_not_determined`.
  - `first_deny_is_denied_and_sets_flag`: request; before answering set rationale `true`; answer denied → returns `Denied`, flag set.
  - `second_deny_is_permanently_denied`: flag set, rationale `true` before, set `false` before answering; answer denied → `PermanentlyDenied`.
  - `first_dismiss_stays_not_determined`: rationale `false` before and after, answer denied → `NotDetermined`, flag not set.
  - `stale_flag_heals_on_request`: flag set, rationale false; request launches; grant + answer granted → `Granted`.
  - `null_result_writes_no_flag`: no started Activity; request; idle 1.1 s → `NotDetermined`, flag not set.
  - `undeclared_permission_throws`: manifest lacks CAMERA (Robolectric's test manifest declares none unless added; declare via `shadowOf(packageManager)` package info `requestedPermissions` for the positive tests) → `IllegalStateException` whose message contains `"android.permission.CAMERA"`.
  - `granted_does_not_launch`: granted → `request` returns `Granted`, `shadowOf(activity).lastRequestedPermission == null`.
  - `foreign_handler_throws`: a `Permission` whose handler is a plain `PermissionHandler` → `IllegalStateException`.
  - `status_without_activity_reads_rationale_as_false`: flag set, no Activity → `PermanentlyDenied`.
  - `PermissionsAndroidTest.install_returns_one_controller`: two `install` calls return the same instance, `controller` returns it, `controller` before install throws.

- [ ] **Step 2: Run to verify they fail**

Run: `./gradlew :permission-core:testAndroidHostTest --tests 'dev.lowtide.permission.AndroidPermissionControllerTest' --tests 'dev.lowtide.permission.PermissionsAndroidTest'`
Expected: compilation FAILS.

- [ ] **Step 3: Implement** the files above. `status()` follows the order in Global Constraints; rationale = any of `requestedPermissions` with `ActivityCompat.shouldShowRequestPermissionRationale(tracker.top(), p)`, `false` when `top()` is null. `request()` per spec: manifest check (`getPackageInfo(packageName, GET_PERMISSIONS).requestedPermissions`), early returns, launch, set the flag when the result is non-null and (any value `true` or rationale after is `true`), then return `status()`. `openAppSettings()`: `ACTION_APPLICATION_DETAILS_SETTINGS` + `Uri.fromParts("package", pkg, null)` + `FLAG_ACTIVITY_NEW_TASK`, falling back to `Settings.ACTION_SETTINGS` on `ActivityNotFoundException`.

- [ ] **Step 4: Run to verify they pass** — same command; Expected: all PASS, plus the existing 20 host tests.

- [ ] **Step 5: Commit**

```bash
git add permission-core
git commit -m "Android: PermissionController infers the seven states; Permission is an open interface"
```

### Task 2: Four permission modules

**Files (repeat per module `<m>` ∈ camera, microphone, notifications, location; object `<O>` ∈ CameraPermission, MicrophonePermission, NotificationsPermission, LocationPermission):**
- Create: `permission-<m>/build.gradle.kts` (copy of core's: KMP + android library + `maven-publish`, namespace `dev.lowtide.permission.<m>`, `explicitApi()`, `commonMain` `api(project(":permission-core"))`, `androidMain` `implementation(libs.androidx.core)`, host test deps junit + robolectric, `withHostTest { isIncludeAndroidResources = true }`, opt-in `dev.lowtide.permission.PermissionModuleApi`)
- Create: `permission-<m>/src/commonMain/kotlin/dev/lowtide/permission/<m>/<O>.kt` — `public object <O> : Permission { @PermissionModuleApi override val handler: PermissionHandler = <m>Handler() }` + `internal expect fun <m>Handler(): PermissionHandler`
- Create: `permission-<m>/src/androidMain/kotlin/dev/lowtide/permission/<m>/<O>Handler.android.kt` — `internal actual fun` returning an `AndroidPermissionHandler` with the values in the spec table
- Create: `permission-<m>/src/iosMain/kotlin/dev/lowtide/permission/<m>/<O>Handler.ios.kt` — returns `object : IosPermissionHandler {}`
- Test: `permission-<m>/src/androidHostTest/kotlin/dev/lowtide/permission/<m>/<O>HandlerTest.kt`
- Modify: `settings.gradle.kts` (include the four, after `:permission-ui-compose`)
- Modify: `gradle/libs.versions.toml` (`androidx-core = "1.18.0"`, library `androidx-core = { module = "androidx.core:core", version.ref = "androidx-core" }`)

**Interfaces:**
- Consumes: Task 1's `Permission`, `PermissionHandler`, `AndroidPermissionHandler`, `IosPermissionHandler`, `@PermissionModuleApi`.
- Produces: `CameraPermission`, `MicrophonePermission`, `NotificationsPermission`, `LocationPermission` (public objects).

- [ ] **Step 1: Write the failing tests** (handler obtained as `<O>.handler as AndroidPermissionHandler`):
  - Camera: `requests_camera` (`requestedPermissions(35) == listOf(CAMERA)`), `granted_is_granted`, `no_camera_feature_is_unavailable` (`shadowOf(packageManager).setSystemFeature(FEATURE_CAMERA_ANY, false)`), `camera_disabled_by_policy_is_restricted` (`shadowOf(devicePolicyManager).setCameraDisabled(null, true)`).
  - Microphone: `requests_record_audio`, `granted_is_granted`, `no_microphone_is_unavailable`, `unmute_restriction_is_restricted` (`shadowOf(userManager).setUserRestriction(Process.myUserHandle(), DISALLOW_UNMUTE_MICROPHONE, true)`).
  - Notifications: `requests_post_notifications_on_33` (`requestedPermissions(33) == listOf(POST_NOTIFICATIONS)`), `no_runtime_dialog_below_33` (`requestedPermissions(32) == emptyList()`), `enabled_is_granted`, `notifications_off_in_settings_is_not_granted` (`shadowOf(notificationManager).setNotificationsEnabled(false)` with POST_NOTIFICATIONS granted → `grantedStatus == null`).
  - Location: `requests_fine_and_coarse` (exactly `[ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION]`), `fine_is_granted`, `coarse_only_is_limited_even_when_fine_is_blocked` → `Limited(LimitedReason.ApproximateLocation)`, `no_location_feature_is_unavailable`, `share_location_restriction_is_restricted`.

- [ ] **Step 2: Run to verify they fail**

Run: `./gradlew :permission-camera:testAndroidHostTest :permission-microphone:testAndroidHostTest :permission-notifications:testAndroidHostTest :permission-location:testAndroidHostTest`
Expected: compilation FAILS.

- [ ] **Step 3: Implement** the handlers with the spec table's values (`flagKey` = module name).

- [ ] **Step 4: Run to verify they pass** — same command; Expected: all PASS.

- [ ] **Step 5: Commit**

```bash
git add settings.gradle.kts gradle/libs.versions.toml permission-camera permission-microphone permission-notifications permission-location
git commit -m "Add camera, microphone, notifications and location permission modules"
```

### Task 3: Sample and README

**Files:**
- Modify: `sample/shared/build.gradle.kts` (commonMain `api(project(":permission-<m>"))` ×4)
- Modify: `sample/shared/src/commonMain/kotlin/dev/lowtide/permission/sample/SampleApp.kt` — `@Composable public fun SampleApp(controller: PermissionController)`; rows from `samplePermissions: List<Permission> = listOf(CameraPermission, MicrophonePermission, NotificationsPermission, LocationPermission)`; row title from a `label` (`"Camera"`, `"Microphone"`, `"Notifications"`, `"Location"`) since objects have no `name`; the fake-controller card only when `controller is FakePermissionController`
- Modify: `sample/shared/src/commonMain/kotlin/dev/lowtide/permission/sample/FakePermissionController.kt` — statuses keyed by `samplePermissions`
- Modify: `sample/shared/src/iosMain/kotlin/dev/lowtide/permission/sample/MainViewController.kt` — `SampleApp(remember { FakePermissionController() })`
- Create: `sample/androidApp/src/main/kotlin/dev/lowtide/permission/sample/android/SampleApplication.kt` — `onCreate` calls `PermissionsAndroid.install(this)`
- Modify: `sample/androidApp/src/main/kotlin/dev/lowtide/permission/sample/android/MainActivity.kt` — `SampleApp(PermissionsAndroid.controller)`
- Modify: `sample/androidApp/src/main/AndroidManifest.xml` — `android:name=".SampleApplication"`, `<uses-permission>` for CAMERA, RECORD_AUDIO, POST_NOTIFICATIONS, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION; replace the "No <uses-permission> yet" comment
- Modify: `README.md` — dependency example per module, "the app declares `<uses-permission>` itself", Android `install` in `Application.onCreate`

- [ ] **Step 1: Implement** the changes above (no new tests: the sample is not tested; existing Compose test cases in `permission-ui-compose` do not reference `Permission`).

- [ ] **Step 2: Full build once**

Run: `./gradlew build`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add sample README.md
git commit -m "Sample: real Android controller over the four permission modules"
```
