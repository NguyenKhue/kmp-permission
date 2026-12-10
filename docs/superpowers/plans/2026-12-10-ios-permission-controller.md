# iOS PermissionController Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A real iOS `PermissionController` for camera, microphone, notifications and foreground location, returning the same seven `PermissionStatus` values as Android.

**Architecture:** `permission-core/iosMain` gets the behavioural hook `IosPermissionHandler` (status, canPrompt, prompt, Info.plist keys), an internal `IosPermissionController` that checks Info.plist, serialises requests with a `Mutex`, runs handlers on the main dispatcher and re-reads the status after each prompt, and the public entry `PermissionsIos.controller`. Each permission module replaces its empty iOS actual with a real handler that talks to its own framework; location adds a delegate and a pure `PromptWaiter`.

**Tech Stack:** Kotlin 2.5.0 Multiplatform (Kotlin/Native, iOS SDK 27.2, deployment target 18.2), kotlinx-coroutines 1.11.0 (+ test), kotlin-test.

**Spec:** `docs/superpowers/specs/2026-12-10-ios-permission-controller-design.md`

## Global Constraints

- `explicitApi()`; `IosPermissionHandler` stays `@PermissionModuleApi`; no `expect`/`actual` classes or objects.
- `permission-core` imports only `platform.Foundation`, `platform.UIKit`, `platform.darwin` on iOS — never AVFoundation, AVFAudio, UserNotifications or CoreLocation.
- Each module imports only its own framework (+ Foundation/UIKit/darwin).
- Raw status values are compared to the platform constants by name, never by integer literal; unknown values → `PermissionStatus.PermanentlyDenied` plus `NSLog("kmp-permission: …")`.
- Platform imports (verified in the 2.5.0 platform klibs): `AVAuthorizationStatus*` are `Long` constants; `AVAudioApplicationRecordPermission*` are `Long`; `UNAuthorizationStatus*` are `Long`, `UNAuthorizationOption*` are `ULong`; `kCLAuthorizationStatus*` are `Int`; `CLAccuracyAuthorization` is a Kotlin enum (read it inside `runCatching`).
- Missing Info.plist key → `IllegalStateException` whose message contains the key, thrown before any handler call.
- `openURL` is always the three-argument overload `openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)`, never `canOpenURL`.
- Tests run in `iosSimulatorArm64Test`; tests run on the main thread, so production code must never hard-code `Dispatchers.Main` where a test drives it (inject the dispatcher).

## Review Focus

- A completion handler that fires twice, or after cancellation → no crash (`suspendCancellableCoroutine` + `if (cont.isActive) cont.resume(Unit)`) → Task 2 camera/mic/notifications code review; Task 3 test `finishes_once`.
- Location prompt where the status does not change (user backgrounds the app with the prompt up) → returns at the next `didBecomeActive` → Task 3 test `active_again_after_resign_finishes`.
- ~~Location request when no prompt appears at all → returns after the no-prompt timeout~~ **Amended after the simulator run:** the iOS 27.2 location alert does not resign the app, so the timeout fired while the alert was up. `PromptWaiter` has no timeout; it waits for the delegate (or active-after-resign) → Task 3 tests `waits_while_the_prompt_is_up`, `resign_alone_does_not_finish` replace `no_resign_times_out` and `resign_cancels_the_timeout`.
- Request cancelled while its prompt is up → the mutex is released, the next request runs → Task 1 test `cancelled_request_releases_the_next`.
- Notifications in provisional → `request()` still prompts → Task 2 test `notifications_can_prompt_from_provisional`.

---

### Task 1: Core hook, controller, entry point

**Files:**
- Modify: `permission-core/src/iosMain/kotlin/dev/lowtide/permission/IosPermissionHandler.kt`
- Create: `permission-core/src/iosMain/kotlin/dev/lowtide/permission/IosPermissionController.kt` (controller, `InfoPlist`, `SettingsOpener`)
- Create: `permission-core/src/iosMain/kotlin/dev/lowtide/permission/PermissionsIos.kt`
- Modify: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/PermissionController.kt` (KDoc only: drop the "Skeleton" paragraph; say Android uses `PermissionsAndroid.install`, iOS `PermissionsIos.controller`)
- Test: `permission-core/src/iosTest/kotlin/dev/lowtide/permission/IosPermissionControllerTest.kt`

**Interfaces (produces):**
```kotlin
@PermissionModuleApi
public interface IosPermissionHandler : PermissionHandler {
    public val usageDescriptionKeys: List<String>
    public suspend fun status(): PermissionStatus
    public fun canPrompt(current: PermissionStatus): Boolean = current == PermissionStatus.NotDetermined
    public suspend fun prompt()
}
internal fun interface InfoPlist { fun has(key: String): Boolean; companion object { val MainBundle: InfoPlist } }
internal fun interface SettingsOpener { fun open(); companion object { val System: SettingsOpener } }
internal class IosPermissionController(
    infoPlist: InfoPlist = InfoPlist.MainBundle,
    settings: SettingsOpener = SettingsOpener.System,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : PermissionController
public object PermissionsIos { public val controller: PermissionController }  // by lazy, one instance
```
`InfoPlist.MainBundle` = `NSBundle.mainBundle.objectForInfoDictionaryKey(key) != null`. `SettingsOpener.System` dispatches to the main queue (`dispatch_async(dispatch_get_main_queue())`) and opens `NSURL.URLWithString(UIApplicationOpenSettingsURLString)` with the three-argument `openURL`.

- [ ] **Step 1: Write the failing tests** (`runTest`, controller built with `mainDispatcher = StandardTestDispatcher(testScheduler)` or `UnconfinedTestDispatcher`, a fake `InfoPlist` set, a `FakeHandler : IosPermissionHandler` with a mutable `current` status, a `prompts` counter, a `keys` list, an optional `CompletableDeferred<Unit>` gate inside `prompt()` and an `onPrompt` lambda that sets the next status):
  - `status_reads_the_handler`
  - `request_prompts_and_rereads`: NotDetermined, prompt sets Granted → returns Granted, `prompts == 1`.
  - `request_skips_prompt_when_it_cannot_show`: PermanentlyDenied → returns PermanentlyDenied, `prompts == 0`.
  - `missing_key_throws_before_the_handler`: keys `["NSCameraUsageDescription"]`, plist empty → `IllegalStateException` with the key in the message; `prompts == 0` and status never read.
  - `requests_run_one_at_a_time`: gate the first prompt; launch two requests; second prompt has not started while the first is gated (`prompts == 1`); complete gate → both finish, `prompts == 2` (second handler resets `current` to NotDetermined in its own fake).
  - `cancelled_request_releases_the_next`: gate never completes for the first; cancel its job; a second request (other fake handler) completes.
  - `foreign_handler_throws`: `Permission` whose handler is a bare `PermissionHandler` → `IllegalStateException`.
  - `open_app_settings_uses_the_opener`.
- [ ] **Step 2: Implement** per the spec "Controller" section. `request`: keys check → `mutex.withLock { withContext(mainDispatcher) { … } }`.
- [ ] **Step 3: KDoc** every public/internal type (why, not what), matching the Android files' tone.

### Task 2: Camera, microphone and notifications handlers

**Files (each module, iosMain; replace the placeholder file content):**
- `permission-camera/src/iosMain/kotlin/dev/lowtide/permission/camera/CameraPermissionHandler.ios.kt`
- `permission-microphone/src/iosMain/kotlin/dev/lowtide/permission/microphone/MicrophonePermissionHandler.ios.kt`
- `permission-notifications/src/iosMain/kotlin/dev/lowtide/permission/notifications/NotificationsPermissionHandler.ios.kt`
- Tests: `permission-<m>/src/iosTest/kotlin/dev/lowtide/permission/<m>/<M>PermissionHandlerIosTest.kt`
- Modify each module's `commonMain` object KDoc: replace "iOS: placeholder…" with the iOS behaviour and the Info.plist key (camera `NSCameraUsageDescription`, microphone `NSMicrophoneUsageDescription`, notifications none).
- Modify each module's `build.gradle.kts`: `commonTest` also gets `libs.kotlinx.coroutines.test` (only if a test needs it).

**Interfaces (produces), each `internal`:**
- `fun cameraStatusOf(raw: AVAuthorizationStatus): PermissionStatus`; `class CameraIosHandler : IosPermissionHandler` (keys `["NSCameraUsageDescription"]`).
- `fun microphoneStatusOf(raw: AVAudioApplicationRecordPermission): PermissionStatus`; `class MicrophoneIosHandler` (keys `["NSMicrophoneUsageDescription"]`).
- `fun notificationsStatusOf(raw: UNAuthorizationStatus): PermissionStatus`; `class NotificationsIosHandler` (keys `[]`, `canPrompt` = NotDetermined or `Limited(ProvisionalNotifications)`), request options `UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound`.
- The `actual fun xxxHandler()` returns the class instance.

- [ ] **Step 1: Tests** — each mapping, one case per constant plus an unknown value (`99L`) → `PermanentlyDenied`; `notifications_can_prompt_from_provisional` (`canPrompt(Limited(ProvisionalNotifications))` true, `canPrompt(Granted)` and `canPrompt(PermanentlyDenied)` false); camera/mic `canPrompt` only NotDetermined.
- [ ] **Step 2: Implement.** Requests via `suspendCancellableCoroutine { cont -> api { _ -> if (cont.isActive) cont.resume(Unit) } }`. Notifications `status()` wraps `getNotificationSettingsWithCompletionHandler` the same way (a null settings object → `NotDetermined`).

### Task 3: Location handler and PromptWaiter

**Files:**
- Modify: `permission-location/src/iosMain/kotlin/dev/lowtide/permission/location/LocationPermissionHandler.ios.kt`
- Create: `permission-location/src/iosMain/kotlin/dev/lowtide/permission/location/PromptWaiter.kt`
- Test: `permission-location/src/iosTest/kotlin/dev/lowtide/permission/location/LocationPermissionHandlerIosTest.kt`, `PromptWaiterTest.kt`
- Modify: `permission-location/build.gradle.kts` (`commonTest` + `libs.kotlinx.coroutines.test`)
- Modify the `LocationPermission` KDoc (iOS behaviour, key `NSLocationWhenInUseUsageDescription`).

**Interfaces (produces), `internal`:**
- `fun locationStatusOf(raw: CLAuthorizationStatus, reducedAccuracy: Boolean): PermissionStatus`
- `class PromptWaiter(noPromptTimeout: Duration = 3.seconds)`:
  - `suspend fun await(start: () -> Unit)` — arms itself, calls `start()`, suspends until finished; after finishing every later event is ignored; cancellation disarms.
  - `fun onAuthorizationChanged(determined: Boolean)` — finishes when `determined` and armed.
  - `fun onWillResignActive()`; `fun onDidBecomeActive()` — becoming active after a resign while armed finishes.
  - the timeout: if armed and no resign has been seen after `noPromptTimeout`, finish (use `withTimeoutOrNull` / a `delay` raced in the coroutine; virtual time in tests).
- `class LocationIosHandler : IosPermissionHandler`: one lazily created `CLLocationManager` + a strongly held `LocationDelegate : NSObject(), CLLocationManagerDelegateProtocol` (override `locationManagerDidChangeAuthorization(manager)` → `waiter.onAuthorizationChanged(manager.authorizationStatus != kCLAuthorizationStatusNotDetermined)`); `NSNotificationCenter` observers for `UIApplicationWillResignActiveNotification` / `UIApplicationDidBecomeActiveNotification` registered only for the duration of `prompt()` (removed in `finally`); `prompt()` returns at once when `UIApplication.sharedApplication.applicationState != UIApplicationState.UIApplicationStateActive`.
- `status()`: `locationStatusOf(manager.authorizationStatus, reduced)` where `reduced = runCatching { manager.accuracyAuthorization == CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy }.getOrElse { NSLog(...); false }`.

- [ ] **Step 1: Tests** — mapping: notDetermined, restricted, denied, whenInUse/always full → Granted, whenInUse reduced → `Limited(ApproximateLocation)`, unknown `99` → PermanentlyDenied. PromptWaiter (`runTest`, virtual time): `changed_finishes`, `not_determined_change_is_ignored`, `active_again_after_resign_finishes`, `active_without_resign_does_not_finish` (before the timeout), `no_resign_times_out`, `resign_cancels_the_timeout` (advance past 3 s after a resign → still waiting), `finishes_once` (two events after finishing → no exception), `events_before_await_are_ignored`, `cancel_disarms`.
- [ ] **Step 2: Implement.**

### Task 4: Sample on the real iOS controller

**Files:**
- Modify: `sample/shared/src/iosMain/kotlin/dev/lowtide/permission/sample/MainViewController.kt` → `SampleApp(PermissionsIos.controller)`.
- Modify: `sample/iosApp/iosApp/Info.plist` → `NSCameraUsageDescription`, `NSMicrophoneUsageDescription`, `NSLocationWhenInUseUsageDescription` with short sample strings.
- Modify: `sample/shared/.../SampleApp.kt` KDoc mentioning "iOS passes FakePermissionController".
- Modify: `README.md` iOS usage (entry point, Info.plist keys, no privacy manifest needed).

### Verification (main session only)

`./gradlew iosSimulatorArm64Test`, then `./gradlew build`, then run the sample on an iOS simulator and walk camera deny, microphone allow, notifications allow, location approximate.
