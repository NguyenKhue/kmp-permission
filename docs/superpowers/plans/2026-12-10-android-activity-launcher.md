# Android Activity Tracking and Request Launcher Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give `permission-core` on Android a way to find a started `ComponentActivity` by itself and run one permission request at a time through its `activityResultRegistry`, surviving rotation.

**Architecture:** `PermissionsAndroid.install(application)` registers an `ActivityTracker` (lifecycle callbacks, weak refs to started Activities) and builds a `PermissionRequester` (Mutex, 1 s wait for a foreground Activity, non-lifecycle `register(KEY, RequestMultiplePermissions())`, re-register on the recreated Activity). Everything except `install` is internal; the Android `PermissionController` that uses the requester is a later plan.

**Tech Stack:** Kotlin 2.5.0 Multiplatform `androidMain`, `androidx.activity:activity` 1.13.0, `kotlinx-coroutines-android` 1.11.0, Robolectric 4.18.1 (`@Config(sdk = [35])`), JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-10-android-activity-launcher-design.md`

## Global Constraints

- All new code in `permission-core/src/androidMain/kotlin/dev/lowtide/permission/`, package `dev.lowtide.permission`; nothing in commonMain or iosMain changes.
- Only `PermissionsAndroid` is public (KDoc on it and on `install`); `ActivityTracker`, `PermissionRequester` are `internal`.
- No Compose dependency in `permission-core`; Android dependency is `androidx.activity:activity` (not `activity-compose`), version ref `androidx-activity` (1.13.0).
- Wait for a foreground Activity: exactly `1.seconds`. Registry key: `"dev.lowtide.permission.request"`. Log tag: `"kmp-permission"`, `Log.w` when a request is skipped.
- Track **started** Activities (onStart..onStop), not resumed.
- `register`/`unregister`/`launch` run on the main thread (`Dispatchers.Main.immediate`), whatever thread the caller is on.
- Tests: Robolectric in `permission-core/src/androidHostTest`, `@RunWith(RobolectricTestRunner::class)` + `@Config(sdk = [35])`, Activities from `Robolectric.buildActivity(...)`. Drive the main looper with `shadowOf(Looper.getMainLooper()).idle()` / `.idleFor(...)`; run requests as `CoroutineScope(Dispatchers.Main).async { … }` and assert on the `Deferred`.
- Light verification (skeleton stage): host tests per task, one `./gradlew build` at the end; no emulator.

## Review Focus

- The caller's coroutine is cancelled while the system dialog is up → the launcher is unregistered, the Mutex is released, a later result is ignored → Task 2 test `cancelling_releases_the_next_request`.
- `request` called from a background thread → still registers and launches on main → Task 2 test `request_from_a_background_thread_launches_on_main`.
- The top Activity stops while an older one is still started → the older one becomes the target → Task 1 test `stopping_the_top_falls_back_to_the_previous_started`.
- A destroyed Activity is never returned (no leak through the tracker) → Task 1 test `destroyed_activity_is_forgotten`.
- Two back-to-back requests reuse the same key → both complete → Task 2 test `concurrent_requests_run_one_after_the_other`.

---

### Task 1: ActivityTracker

**Files:**
- Modify: `gradle/libs.versions.toml` (library `androidx-activity = { module = "androidx.activity:activity", version.ref = "androidx-activity" }`, library `kotlinx-coroutines-android = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-android", version.ref = "coroutines" }`; move the `androidx-activity` version out from under the "Sample app only" comment, since the library now uses it)
- Modify: `permission-core/build.gradle.kts` (`androidMain.dependencies { implementation(libs.androidx.activity); implementation(libs.kotlinx.coroutines.android) }`; `androidHostTest` deps `libs.junit`, `libs.robolectric`; `withHostTest { isIncludeAndroidResources = true }`)
- Create: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/ActivityTracker.kt`
- Test: `permission-core/src/androidHostTest/kotlin/dev/lowtide/permission/ActivityTrackerTest.kt`

**Interfaces:**
- Produces:
  - `internal class ActivityTracker : Application.ActivityLifecycleCallbacks`
  - `fun top(): Activity?` — most recently started Activity that is still started, else null.
  - `suspend fun awaitTop(timeout: Duration): Activity?` — `top()` if non-null, else suspends until the next `onActivityStarted` or `timeout`, returning null on timeout.
  - `internal interface ActivityTracker.Listener { fun onCreated(activity: Activity); fun onDestroyed(activity: Activity) }` and `fun addListener(listener: Listener)` / `fun removeListener(listener: Listener)`.
  - Activities held only through `WeakReference`.

- [ ] **Step 1: Write the failing tests** — the tracker is attached with `application.registerActivityLifecycleCallbacks(tracker)` before building Activities.
  - `top_is_the_most_recently_started`: start A, start B → `top() === B`.
  - `stopping_the_top_falls_back_to_the_previous_started`: start A, start B, stop B → `top() === A`.
  - `destroyed_activity_is_forgotten`: start A, stop + destroy A → `top() == null`.
  - `await_returns_an_activity_started_within_the_timeout`: no Activity; `awaitTop(1.seconds)` running; `idleFor(300.milliseconds)`; start A; idle → result `=== A`.
  - `await_times_out_with_null`: no Activity; `awaitTop(1.seconds)`; `idleFor(1100.milliseconds)` → completed with `null`.
  - `listener_sees_create_and_destroy`: listener records events; create A, destroy A → `["created A", "destroyed A"]`.

- [ ] **Step 2: Run to verify they fail**

Run: `./gradlew :permission-core:testAndroidHostTest --tests 'dev.lowtide.permission.ActivityTrackerTest'`
Expected: compilation FAILS (`ActivityTracker` unresolved).

- [ ] **Step 3: Implement `ActivityTracker` in `ActivityTracker.kt`** — an ordered list of `WeakReference<Activity>` for started Activities (add on start, remove on stop/destroy, prune cleared refs on read); waiters as a `MutableSharedFlow`/`CompletableDeferred` completed from `onActivityStarted`, awaited under `withTimeoutOrNull`.

- [ ] **Step 4: Run to verify they pass** — same command; Expected: 6 tests PASS.

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml permission-core
git commit -m "Android: ActivityTracker keeps the started Activities"
```

### Task 2: PermissionRequester and PermissionsAndroid.install

**Files:**
- Create: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/PermissionRequester.kt`
- Create: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/PermissionsAndroid.kt`
- Test: `permission-core/src/androidHostTest/kotlin/dev/lowtide/permission/PermissionRequesterTest.kt`
- Test: `permission-core/src/androidHostTest/kotlin/dev/lowtide/permission/PermissionsAndroidTest.kt`

**Interfaces:**
- Consumes: Task 1's `ActivityTracker` (`awaitTop`, `Listener`, `addListener`).
- Produces:
  - `internal class PermissionRequester(tracker: ActivityTracker, foregroundWait: Duration = 1.seconds)`
  - `suspend fun request(permissions: Array<String>): Map<String, Boolean>?` — the grant map from the dialog; `null` when no dialog result exists (no started Activity after the wait, the Activity finished, an empty result, or the coroutine was cancelled). The future controller re-reads status on `null`. Throws `IllegalStateException` when the top Activity is not an `ActivityResultRegistryOwner`.
  - `internal companion object { const val KEY = "dev.lowtide.permission.request"; const val LOG_TAG = "kmp-permission" }`
  - `public object PermissionsAndroid { public fun install(application: Application) }` — idempotent; first call creates and registers the tracker and requester; `internal val requester: PermissionRequester` (throws `IllegalStateException("PermissionsAndroid.install was not called")` before install).

- [ ] **Step 1: Write the failing tests** — results are delivered the way the platform does: read the request code with `shadowOf(activity).lastRequestedPermission`, then call `activity.onRequestPermissionsResult(code, perms, grants)` on the (possibly recreated) Activity.
  - `launches_on_the_started_activity_and_returns_the_grants`: A started; request `[CAMERA]`; deliver granted → `mapOf(CAMERA to true)`.
  - `no_foreground_activity_returns_null_after_one_second_and_logs`: nothing started; request; `idleFor(1100.milliseconds)` → `null`; `ShadowLog.getLogsForTag("kmp-permission")` has one `Log.w`; nothing launched.
  - `activity_started_during_the_wait_gets_the_dialog`: nothing started; request; `idleFor(300.milliseconds)`; start A → A received the permission request.
  - `concurrent_requests_run_one_after_the_other`: A started; request `[CAMERA]` and `[RECORD_AUDIO]` together → only CAMERA requested; deliver it → RECORD_AUDIO requested next; deliver → both deferreds complete with their own map.
  - `result_survives_rotation`: A started; request; `controller.recreate()` (new instance A2); deliver on A2 → grant map returned.
  - `finishing_activity_returns_null_and_unregisters`: A started; request; finish + destroy A → `null`; a following request on a new Activity B launches normally.
  - `empty_result_returns_null`: deliver `onRequestPermissionsResult(code, emptyArray(), IntArray(0))` → `null`.
  - `cancelling_releases_the_next_request`: request; cancel its deferred; a second request launches; delivering the first code changes nothing.
  - `request_from_a_background_thread_launches_on_main`: call from `Dispatchers.Default` → A received the permission request.
  - `plain_activity_throws`: only an `android.app.Activity` started → `IllegalStateException`.
  - `PermissionsAndroidTest.install_twice_keeps_one_requester`: `install(app)` twice → same `requester` instance; before install `requester` throws `IllegalStateException`. (Reset the singleton between tests through an `internal fun resetForTest()`.)

- [ ] **Step 2: Run to verify they fail**

Run: `./gradlew :permission-core:testAndroidHostTest --tests 'dev.lowtide.permission.PermissionRequesterTest' --tests 'dev.lowtide.permission.PermissionsAndroidTest'`
Expected: compilation FAILS.

- [ ] **Step 3: Implement** —
  - `request`: `mutex.withLock { withContext(Dispatchers.Main.immediate) { … } }`; `awaitTop(foregroundWait)` null → `Log.w(LOG_TAG, …)`, return null; not an `ActivityResultRegistryOwner` → throw; `suspendCancellableCoroutine` that registers `KEY` with the no-`LifecycleOwner` overload of `register`, launches, and resumes from the callback (empty map → `null`).
  - Rotation: as a `Listener`, while a request is pending, on `onDestroyed` of the launching Activity with `isChangingConfigurations` keep waiting; on the next `onCreated` register `KEY` again on the new Activity's registry with the same callback. On `onDestroyed` with `isFinishing` (and not changing configurations) resume with `null`.
  - Always `unregister()` the current launcher when resuming or on `invokeOnCancellation` (post to main).

- [ ] **Step 4: Run to verify they pass** — same command; Expected: 11 tests PASS.

- [ ] **Step 5: Full build once**

Run: `./gradlew build`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add permission-core
git commit -m "Android: PermissionRequester and PermissionsAndroid.install"
```
