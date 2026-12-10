# Android runtime permissions: check, request, result mechanics (minSdk 24 to API 37, as of Dec 2026)

Method: primary sources were read directly. That means AOSP `main` source (frameworks/base `Activity.java`, `PermissionService.kt`, `Settings.java`, `NotificationManager.java`; the PermissionController module `GrantPermissionsActivity`, `GrantPermissionsViewModel` and the `grantPermissions/*GrantBehavior.kt` files), androidx `androidx-main` source (`ActivityResultContracts.kt`, `ActivityResultRegistry.kt`, the compose `ActivityResultRegistry.kt`, `ComponentActivity.kt`, `ContextCompat`, `ActivityCompat`, `PermissionChecker`), Accompanist permissions source, Robolectric shadows, androidx.test `GrantPermissionRule`, and developer.android.com guides. Every claim below is tagged **[doc]** (official documentation), **[src]** (read in source; this is implementation behavior that can change without notice), **[obs]** (observed in this session) or **[inf]** (my inference).

---

## 1. Checking: ContextCompat.checkSelfPermission vs PermissionChecker vs Context.checkSelfPermission, and special app-access checks

### Takeaway
For runtime ("dangerous") permissions the right primitive is `ContextCompat.checkSelfPermission`. It wraps `Context.checkPermission(perm, myPid, myUid)` and has one compat shim: on API < 33, `POST_NOTIFICATIONS` maps to `areNotificationsEnabled()`. `PermissionChecker.checkSelfPermission` also consults AppOps and can return a third value, `PERMISSION_DENIED_APP_OP`. Special app access has no runtime-permission state at all: each kind has its own boolean API and must be re-checked on resume.

### Cited Findings
- `ContextCompat.checkSelfPermission(context, permission)` is the documented way to check. It returns `PERMISSION_GRANTED` or `PERMISSION_DENIED`, and the guide says "You must check whether you have a permission every time you perform an operation that requires that permission." **[doc]** — [Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Implementation: if `SDK_INT < 33 && permission == POST_NOTIFICATIONS`, it returns `NotificationManagerCompat.from(context).areNotificationsEnabled() ? GRANTED : DENIED`. Otherwise it returns `context.checkPermission(permission, Process.myPid(), Process.myUid())`. **[src]** — [ContextCompat.java](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/core/core/src/main/java/androidx/core/content/ContextCompat.java)
- `PermissionChecker.checkPermission(...)` works in two steps. It first calls `context.checkPermission(permission, pid, uid)`. On `PERMISSION_DENIED` it returns `PERMISSION_DENIED`. Otherwise it maps the permission to an app-op via `AppOpsManagerCompat.permissionToOp(permission)`; if there is no op it returns `GRANTED`. For a self-check it calls `AppOpsManagerCompat.checkOrNoteProxyOp(...)`, and for another caller it calls `noteProxyOpNoThrow(...)`. It returns `PERMISSION_GRANTED` only when the op mode is `MODE_ALLOWED`; otherwise it returns `PERMISSION_DENIED_APP_OP`. `PermissionChecker.checkSelfPermission(ctx, perm)` passes `myPid/myUid/getPackageName()`. **[src]** — [PermissionChecker.java](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/core/core/src/main/java/androidx/core/content/PermissionChecker.java)
- `ActivityCompat.shouldShowRequestPermissionRationale` returns `false` for `POST_NOTIFICATIONS` on API < 33 ("notification permission doesn't exist before T"). `ActivityCompat.requestPermissions` strips `POST_NOTIFICATIONS` from the request array on API < 33. On API 31 it calls the platform method through a reflection workaround for an Android 12 memory leak (androidx PR 435). **[src]** — [ActivityCompat.java](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/core/core/src/main/java/androidx/core/app/ActivityCompat.java)
- Accompanist computes status with `ContextCompat.checkSelfPermission(...) == PERMISSION_GRANTED`, and when not granted with `PermissionStatus.Denied(ActivityCompat.shouldShowRequestPermissionRationale(activity, permission))`. **[src]** — [Accompanist PermissionsUtil.kt](https://github.com/google/accompanist/blob/main/permissions/src/main/java/com/google/accompanist/permissions/PermissionsUtil.kt)
- Special permissions "operate differently than runtime permissions" and each has its own check function, for example `AlarmManager#canScheduleExactAlarms()` for `SCHEDULE_EXACT_ALARM` and `Environment#isExternalStorageManager()` for `MANAGE_EXTERNAL_STORAGE`. The documented flow is: send the user to Settings by Intent ("there is no permission dialog"), then check in `onResume()`. **[doc]** — [Request special permissions](https://developer.android.com/training/permissions/requesting-special)
- `NotificationManager.canUseFullScreenIntent()`: "From Android UPSIDE_DOWN_CAKE [34], apps may not have permission to use USE_FULL_SCREEN_INTENT." When denied, the notification shows as an expanded heads-up notification on the lockscreen. Request access with `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`. **[src/javadoc]** — [NotificationManager.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/app/NotificationManager.java)
- Before sending a notification, check `areNotificationsEnabled()`. On Android 16+ there is also a separate "promoted notifications" (Live Update) permission check. **[doc]** — [Notification runtime permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- `SCHEDULE_EXACT_ALARM` is not pre-granted to fresh installs of apps targeting 33+. It is denied after backup and restore to an Android 14 device, and pre-granted on OS upgrade if the app already had it. `USE_EXACT_ALARM` is granted automatically, cannot be revoked by the user, and is limited by Play policy. **[doc]** — [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms/schedule)

### Inferences
- **[inf]** `PermissionChecker` matters mainly for (a) legacy apps (targetSdk < 23), where a Settings revocation flips the app-op rather than the permission bit, and (b) IPC callers. A library targeting modern SDKs can use `ContextCompat.checkSelfPermission` for runtime permissions. It should not call `PermissionChecker` routinely, because the non-self path *notes* an op, which counts as a data access in privacy dashboards.
- **[inf]** Special-access checks the library will need, by permission (API levels from platform knowledge; only the starred ones were verified this session):
  - `SYSTEM_ALERT_WINDOW` (overlay): `Settings.canDrawOverlays(ctx)`, API 23.
  - `SCHEDULE_EXACT_ALARM`: `AlarmManager.canScheduleExactAlarms()`, API 31.★
  - `MANAGE_EXTERNAL_STORAGE`: `Environment.isExternalStorageManager()`, API 30.★
  - `USE_FULL_SCREEN_INTENT`: `NotificationManager.canUseFullScreenIntent()`, API 34.★
  - `REQUEST_INSTALL_PACKAGES`: `PackageManager.canRequestPackageInstalls()`, API 26.
  - Battery optimization: `PowerManager.isIgnoringBatteryOptimizations(pkg)`, API 23.
  - Notifications overall: `NotificationManagerCompat.areNotificationsEnabled()`, all APIs.★
  - Per-channel: `NotificationChannel.getImportance() != IMPORTANCE_NONE`, API 26.
  
  These are booleans with no NotDetermined state. Map them to `Granted` or `Denied`, never `DeniedPermanently`, because the user can always flip them in Settings.

### Gaps
- I did not re-verify the API levels of `Settings.canDrawOverlays`, `canRequestPackageInstalls` or `isIgnoringBatteryOptimizations` against the reference pages in this session. They come from platform knowledge.
- I found no official statement that lists exactly when `checkSelfPermission` and `PermissionChecker` disagree for apps targeting 23+.

---

## 2. Requesting: contracts, ActivityResultRegistry rules, Compose launcher, legacy API, headless approaches, configuration change and process death

### Takeaway
Every request path ends in the platform `Activity.requestPermissions`. That method fires an implicit intent (`PackageManager.buildRequestPermissionsIntent`) to the PermissionController's `GrantPermissionsActivity` through `startActivityForResult`. The result comes back through `onActivityResult` routing as `onRequestPermissionsResult`. androidx re-wraps the result as an `ActivityResult` keyed by a registry key.

The result survives configuration change and process death only through `ActivityResultRegistry`'s saved state. Delivery therefore goes to whatever callback is *re-registered* under the same key. A suspended coroutine in the old process cannot receive it.

### Cited Findings
- **Platform `Activity.requestPermissions(String[], int)`** delegates to the `deviceId` overload. That overload:
  - throws if `requestCode < 0`;
  - when another request is in flight (`mHasCurrentPermissionsRequest`), logs "Can request only one set of permissions at a time" and dispatches `onRequestPermissionsResult` **with empty arrays (= cancellation)**;
  - throws for renounced permissions;
  - otherwise builds the intent through `packageManager.buildRequestPermissionsIntent(permissions)`, calls `startActivityForResult(REQUEST_PERMISSIONS_WHO_PREFIX, intent, requestCode, null)` and sets `mHasCurrentPermissionsRequest = true`.
  
  **[src]** — [Activity.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/app/Activity.java)
- `mHasCurrentPermissionsRequest` is saved to and restored from the instance-state Bundle (`HAS_CURRENT_PERMISSIONS_REQUEST_KEY`). `dispatchRequestPermissionsResult` clears it, then reads `EXTRA_REQUEST_PERMISSIONS_NAMES` and `EXTRA_REQUEST_PERMISSIONS_RESULTS` from the result Intent; if `data == null` ("package installer crashed") it uses empty arrays. **[src]** — [Activity.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/app/Activity.java)
- The platform Javadoc says the request "may start an activity … you should be prepared that your activity may be paused and resumed. Further, granting some permissions may require a restart of your application. In such a case, the system will recreate the activity stack before delivering the result." Activities with `noHistory=true` cannot receive the result. An interrupted request yields "empty permissions and results arrays which should be treated as a cancellation." **[src/javadoc]** — [Activity.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/app/Activity.java)
- **androidx `ComponentActivity`**: the registry's `onLaunch` handles `ACTION_REQUEST_PERMISSIONS` by calling `ActivityCompat.requestPermissions(activity, permissions, requestCode)`. `onRequestPermissionsResult` re-dispatches to `activityResultRegistry.dispatchResult(requestCode, RESULT_OK, Intent().putExtra(EXTRA_PERMISSIONS…).putExtra(EXTRA_PERMISSION_GRANT_RESULTS…))`. **[src]** — [ComponentActivity.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/ComponentActivity.kt)
- **`RequestMultiplePermissions`** (`Array<String>` to `Map<String, Boolean>`):
  - `getSynchronousResult` returns `emptyMap()` for empty input, and **returns all-true without showing UI if every permission is already granted**; otherwise it returns `null` and the request proceeds.
  - `parseResult` returns `emptyMap()` if `resultCode != RESULT_OK`, the intent is null, or either array is null. Otherwise it zips names to `result == PERMISSION_GRANTED`.
  - **[src]** — [ActivityResultContracts.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/result/contract/ActivityResultContracts.kt)
- **`RequestPermission`** (`String` to `Boolean`) builds its intent from the multiple-permission one. `parseResult` returns `false` when the intent is null or not `RESULT_OK`, and otherwise `grantResults.any { it == GRANTED }`. `getSynchronousResult` short-circuits to `true` if the permission is already granted. **[src]** — [ActivityResultContracts.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/result/contract/ActivityResultContracts.kt)
- **Registration rule**: `ActivityResultRegistry.register(key, lifecycleOwner, contract, callback)` does `check(!lifecycle.currentState.isAtLeast(STARTED))` and fails with "LifecycleOwner … is attempting to register while current state is …". With the lifecycle-owner overload, the callback is attached at `ON_START`, detached at `ON_STOP` and unregistered at `ON_DESTROY`. Results that arrive while detached are kept in `pendingResults` / `parsedPendingResults` and delivered at the next `ON_START`. **[src]** — [ActivityResultRegistry.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/result/ActivityResultRegistry.kt)
- There is also a lifecycle-less overload, `register(key, contract, callback)`. It has no STARTED restriction and requires a manual `unregister()`. This is the hook for non-Activity code. Launching an unregistered launcher throws "Attempting to launch an unregistered ActivityResultLauncher …". **[src]** — [ActivityResultRegistry.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/result/ActivityResultRegistry.kt)
- **Saved state**: `onSaveInstanceState` writes the registered request codes, the registered keys, `launchedKeys` and `pendingResults`; `onRestoreInstanceState` restores them. `dispatchResult` delivers immediately only if a callback exists **and** the key is in `launchedKeys`. Otherwise it stores the result as pending. **[src]** — [ActivityResultRegistry.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/result/ActivityResultRegistry.kt)
- **Compose `rememberLauncherForActivityResult`**: `val key = rememberSaveable { UUID.randomUUID().toString() }`, then inside `DisposableEffect(activityResultRegistry, key, contract)` it calls `activityResultRegistry.register(key, contract) { currentOnResult.value(it) }` with `onDispose { realLauncher.unregister() }`. That is the lifecycle-less overload, so it works after STARTED. **[src]** — [activity-compose ActivityResultRegistry.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity-compose/src/main/java/androidx/activity/compose/ActivityResultRegistry.kt)
- Accompanist wires `rememberLauncherForActivityResult(RequestPermission())`. Its callback calls `refreshPermissionStatus()` and then the user lambda. `launchPermissionRequest()` throws `IllegalStateException("ActivityResultLauncher cannot be null")` if the launcher is not yet attached. **[src]** — [Accompanist MutablePermissionState.kt](https://github.com/google/accompanist/blob/main/permissions/src/main/java/com/google/accompanist/permissions/MutablePermissionState.kt)
- The documented recommendation is the `RequestPermission` / `RequestMultiplePermissions` contracts (androidx.activity 1.2.0+, androidx.fragment 1.3.0+). The legacy `requestPermissions(..., REQUEST_CODE)` plus `onRequestPermissionsResult` remains supported ("If request is cancelled, the result arrays are empty"). **[doc]** — [Request runtime permissions](https://developer.android.com/training/permissions/requesting)

### Inferences
- **[inf] Headless request from non-UI code.** There are three options:
  1. Use the registry of the current `ComponentActivity` (`activity.activityResultRegistry.register(uniqueKey, contract, cb)`), launch, and unregister in the callback. This needs a tracked "current resumed ComponentActivity", for example through `Application.ActivityLifecycleCallbacks`.
  2. Add a headless (UI-less) Fragment and use its `registerForActivityResult`. The fragment must be added before STARTED, or you use `registry.register` with a key.
  3. Launch a transparent trampoline Activity that requests and finishes.
  
  Options (1) and (2) inherit the registry's saved-state behavior. Option (3) is the most robust across hosts, because it owns its own registry and lifecycle, but it adds an Activity transition.
- **[inf] Suspend API and process death.** A `suspend fun request(): Result` cannot resume after process death: the continuation lives in the old heap. After death, the registry restores keys and the pending result, then delivers the result only when code **re-registers the same key**. A Compose launcher does this automatically, because `rememberSaveable` restores the UUID and the `DisposableEffect` re-registers. So the robust KMP design is:
  - (a) a Compose layer that relies on `rememberLauncherForActivityResult` and recomputes status from `checkSelfPermission` on recomposition and resume;
  - (b) a core `suspend` API documented as best-effort: on process death it is cancelled, and the app learns the outcome by re-checking status, which is always authoritative.
  
  The "one request at a time" cancellation also means the core should serialize requests with a Mutex.
- **[inf] Configuration change** (no process death): the platform keeps `GrantPermissionsActivity` on top. The result goes to the recreated activity, and the registry's saved state carries `launchedKeys` across the change. An Activity-scoped callback that is re-registered in `onCreate` gets the result. A `ViewModel`-scoped coroutine waiting on a `CompletableDeferred` can be completed if the re-registered callback forwards to it.

### Gaps
- I did not trace the exact platform path that recreates the stack "before delivering the result" for permissions that require a restart. Location precise-to-approximate downgrades and Settings revocations both kill the process (§5).

---

## 3. shouldShowRequestPermissionRationale semantics, dismiss handling, and deriving NotDetermined / Denied / DeniedPermanently

### Takeaway
`shouldShowRequestPermissionRationale` (SSRPR) is a pure function of permission **flags**:
- It returns `false` if the permission is granted.
- It returns `false` if any of `USER_FIXED`, `POLICY_FIXED`, `SYSTEM_FIXED` or `RESTRICTION_REVOKED` is set.
- It returns `true` for `ACCESS_BACKGROUND_LOCATION` on apps targeting 30+ (unless one of the fixed flags is set).
- Otherwise it returns whether `USER_SET` is set.

A first "Deny" sets `USER_SET`. On Android 11+, a second "Deny" uses the `DENY_DONT_ASK_AGAIN` button and sets `USER_FIXED`. Dismissing the dialog (Back or outside tap) is `CANCELED` and **sets no flags**.

When the permission is `USER_FIXED` or policy-fixed, a request shows no UI and returns "denied" immediately. "Never asked" and "permanently denied" both give `(denied, SSRPR=false)`, so a library must persist a per-permission "has requested" bit to tell them apart.

### Cited Findings
- **System implementation** (`PermissionService.shouldShowRequestPermissionRationale`) **[src]** — [PermissionService.kt](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/permission/java/com/android/server/permission/access/permission/PermissionService.kt):
  - If the permission is granted, it returns `false`.
  - `flags = getPermissionFlagsWithPolicy(...)`. If `flags.hasAnyBit(UNREQUESTABLE_MASK)` it returns `false`, where `UNREQUESTABLE_MASK = RESTRICTION_REVOKED | SYSTEM_FIXED | POLICY_FIXED | USER_FIXED`.
  - For `ACCESS_BACKGROUND_LOCATION`, if compat change `BACKGROUND_RATIONALE_CHANGE_ID = 147316723L` (`@EnabledAfter(targetSdkVersion = Q)`, so targetSdk ≥ 30) is enabled, it returns `true`.
  - Otherwise it returns `flags.hasBits(PermissionFlags.USER_SET)`.
- `Activity.shouldShowRequestPermissionRationale(p)` is simply `getPackageManager().shouldShowRequestPermissionRationale(p)`. There is a `deviceId` overload for virtual devices. **[src]** — [Activity.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/app/Activity.java)
- **Which Deny button the dialog shows**: `BasicGrantBehavior.getDenyButton` returns `DenyButton.DENY_DONT_ASK_AGAIN` if `group.isUserSet`, and `DenyButton.DENY` otherwise. **[src]** — [BasicGrantBehavior.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/grantPermissions/BasicGrantBehavior.kt)
- **What each result does** in `GrantPermissionsViewModel.onPermissionGrantResult` **[src]** — [GrantPermissionsViewModel.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/GrantPermissionsViewModel.kt):
  - `CANCELED`: logs `USER_IGNORED`, sets `groupState.state = STATE_SKIPPED` and returns. No grant or revoke happens and no flags change.
  - `DENIED`: revoke with `userFixed = false`.
  - `DENIED_DO_NOT_ASK_AGAIN`: revoke with `userFixed = true`, logged as `USER_DENIED_WITH_PREJUDICE`.
- **Pre-dialog auto-deny**: a requested permission is skipped without UI when `!subGroup.isGrantable`, or when it is policy-fixed and not granted (`IGNORED_POLICY_FIXED`), or when `behavior.isPermissionFixed(group, perm)` (`group.isUserFixed`; `IGNORED_USER_FIXED`). **[src]** — [GrantPermissionsViewModel.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/GrantPermissionsViewModel.kt); [GrantBehavior.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/grantPermissions/GrantBehavior.kt)
- **Pre-dialog auto-grant**: if the group is already fully granted (for example another permission in the same group was granted), the requested permission is granted with no UI. `USER_SET` and `USER_FIXED` are cleared and the request is logged as `AUTO_GRANTED`. Device-admin policy `PERMISSION_POLICY_AUTO_GRANT` / `AUTO_DENY` sets `POLICY_FIXED`. **[src]** — [GrantPermissionsViewModel.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/GrantPermissionsViewModel.kt)
- **What the result Intent contains**: `GrantPermissionsActivity.setResultIfNeeded` returns **the current `pm.checkPermission` state of each originally requested permission**, plus `EXTRA_REQUEST_PERMISSIONS_NAMES` / `_RESULTS`, provided targetSdk ≥ 23 (`shouldReturnPermissionState`). Otherwise both arrays are empty. Back or `finishAfterTransition` uses `setResultIfNeeded(RESULT_CANCELED)`; a normal finish uses `RESULT_OK`. **[src]** — [GrantPermissionsActivity.java](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/GrantPermissionsActivity.java)
- The platform `dispatchRequestPermissionsResult` ignores the resultCode and reads the arrays. androidx then re-dispatches with `RESULT_OK` (§2). A dismissed dialog therefore reaches the app as `{perm: false}`, **not** as an empty map. **[src]** — [Activity.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/app/Activity.java); [ComponentActivity.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/ComponentActivity.kt)
- Official wording: "if the user taps Deny for a specific permission more than once during your app's lifetime of installation on a device, the user will no longer see the system permissions dialog … considered a permanent denial." Also: "the permission might be denied automatically, without the user taking any action. (A permission might be granted automatically as well.)" For debugging, `dumpsys package` flags show `USER_SET` after one deny and `USER_FIXED` after two; reset them with `pm clear-permission-flags PKG PERM user-set user-fixed`. **[doc]** — [Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Notification prompt dismissal is documented explicitly: "If the user swipes away from the dialog … the state of the notification permission doesn't change." **[doc]** — [Notification runtime permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Accompanist's model is `Granted | Denied(shouldShowRationale)`. It does not distinguish never-asked from permanently denied: both are `Denied(false)`. **[src]** — [Accompanist PermissionsUtil.kt](https://github.com/google/accompanist/blob/main/permissions/src/main/java/com/google/accompanist/permissions/PermissionsUtil.kt)
- The docs say not to persist permission *state* (it goes stale after auto-reset, hibernation or Settings changes). Always re-query with `checkSelfPermission`. **[doc]** — [Partial photo/video access – best practices](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)

### Inferences — Android permission state machine (per permission, flags simplified)

```
                        (fresh install / after `pm reset-permissions` / auto-reset)
 [NOT_REQUESTED] flags=∅, granted=false, SSRPR=false
      | request → user Allow ─────────────────────────────▶ [GRANTED] (USER_SET cleared on grant)
      | request → user Deny (DENY button) ─────────────────▶ [DENIED_ONCE] USER_SET, SSRPR=true
      | request → Back/outside tap (CANCELED) ─────────────▶ stays [NOT_REQUESTED] (no flag change), callback {perm:false}
 [DENIED_ONCE]
      | request → Allow ───────────────────────────────────▶ [GRANTED]
      | request → Deny (now DENY_DONT_ASK_AGAIN button) ───▶ [DENIED_FIXED] USER_FIXED, SSRPR=false
      | request → CANCELED ────────────────────────────────▶ stays [DENIED_ONCE]
 [DENIED_FIXED]
      | request → no UI, immediate callback {perm:false}
      | only exit: user grants in Settings (or flags cleared by pm / reset / reinstall)
 [GRANTED]
      | user revokes in Settings → process killed; on relaunch typically USER_SET (± USER_FIXED) → DENIED_*
      | one-time grant expires / auto-reset (hibernation) → back to denied, flags reset (see §5/§7)
 [POLICY_FIXED / SYSTEM_FIXED / RESTRICTION_REVOKED] → like DENIED_FIXED (or GRANTED) with no UI; SSRPR=false
```

- **[inf] Cross-platform mapping.** The core has a persisted `requestedOnce[perm]` bit, written *before* launching the request and never written from a cancel path:
  - `checkSelfPermission == GRANTED` → **Granted**. The partial and limited refinements in §4 apply first.
  - Not granted and `SSRPR == true` → **Denied** (can ask again, show rationale).
  - Not granted, `SSRPR == false`, and `requestedOnce == false` → **NotDetermined**.
  - Not granted, `SSRPR == false`, and `requestedOnce == true` → **DeniedPermanently**, *unless* the last request was dismissed (see the false positives below).
- **[inf] Before/after comparison.** This is the most reliable post-request classification. Capture `ssrprBefore`, launch, then on the callback compute `ssrprAfter`:
  - `!granted && !ssrprBefore && !ssrprAfter && requestedOnce` → permanently denied. That combination is either the "no UI shown" auto-deny or the second Deny.
  - `!granted && ssrprAfter` → soft Denied.
  - `!granted && !ssrprBefore && !ssrprAfter` on a *first* request → either dismissed (CANCELED, still NotDetermined) or policy-fixed. The app cannot tell these apart, so report NotDetermined or Denied, not DeniedPermanently.
  
  One extra heuristic used by some libraries: measure the elapsed time between launch and callback. Under ~200–300 ms implies no dialog was shown. This is a heuristic only (observed in community libraries, not documented).
- **[inf] Known false positives and edge cases of the flag approach:**
  1. **Dismiss after one denial.** The state stays `USER_SET` and SSRPR=true, so the classification is correct.
  2. **Dismiss on the first request.** SSRPR=false, but `requestedOnce` was already written. A naive library reports DeniedPermanently and a later request would still show a dialog. Mitigation: after a callback with `!granted && !ssrprAfter`, keep `requestedOnce=true` but label the state "Denied / unknown". Alternatively, reset `requestedOnce` when the before/after check shows a dismissal is possible.
  3. **User reset the flags in Settings.** For example: deny twice, grant in Settings, then revoke in Settings. The flags after a Settings change are set by the Settings UI and are not guaranteed to be `USER_FIXED`, so the persisted bit can be stale in either direction.
  4. **Auto-reset or hibernation** clears grants. The persisted bit can then claim DeniedPermanently while a dialog would show.
  5. **Group auto-grant.** For example, `READ_CONTACTS` granted implies `WRITE_CONTACTS` is auto-granted with no UI.
  6. **App data clear or reinstall** clears both the persisted bit and the system flags, so they stay consistent.
  7. **`ACCESS_BACKGROUND_LOCATION` on targetSdk ≥ 30** always reports SSRPR=true while requestable, so the rationale heuristic is meaningless for it.
- **[inf] Android 6–10 (API 23–29), from platform history; not re-verified this session.** The second dialog showed a "Don't ask again" checkbox. Checking it set `USER_FIXED`; denying without it kept `USER_SET`. So "two denials = permanent" is specific to Android 11+. On API 24–29 a user can deny indefinitely without becoming fixed. The SSRPR formula is the same (flag-based), so the mapping above still works.

### Gaps
- I did not read the Android 6–10 PermissionController source to confirm the checkbox flow and its flag effects. Treat the API 24–29 description as unverified.
- OEM permission UIs (MIUI, ColorOS, older EMUI) are known in the community to deviate, for example by returning denied without a dialog or ignoring SSRPR. I found no primary source in this session.
- The exact flags Settings writes when the user toggles a permission (whether `USER_FIXED` is set on "Don't allow" in the App-info page) were not verified.

---

## 4. Partial results: approximate vs precise location, READ_MEDIA_VISUAL_USER_SELECTED, background location

### Takeaway
"Partial" on Android means **a subset of the requested permissions is granted**. It shows up in the `RequestMultiplePermissions` result map and in `checkSelfPermission` per permission:
- Location: `COARSE` granted without `FINE` = approximate.
- Photos: `READ_MEDIA_VISUAL_USER_SELECTED` granted without `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` = limited.
- Background location is a separate second step. On targetSdk ≥ 30 the system sends the user to Settings, and a combined foreground+background request is rejected outright with no UI.

### Cited Findings
- **Location accuracy (API 31+)** **[doc]** — [Request location permissions at runtime](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime):
  - The user can choose Approximate even when FINE is requested. Request FINE and COARSE together, because "If you try to request only `ACCESS_FINE_LOCATION`, the system ignores the request on some releases of Android 12". Logcat shows "ACCESS_FINE_LOCATION must be requested with ACCESS_COARSE_LOCATION."
  - Grant table: Precise + While-using or Only-this-time → FINE+COARSE. Approximate + either → COARSE only. Deny → none.
  - Upgrading from approximate to precise means requesting FINE+COARSE again; the system shows a different dialog ("Change to precise location").
  - "If the user downgrades your app's location access from precise to approximate … the system restarts your app's process."
- The PermissionController location prompt logic selects:
  - `LOCATION_FINE_UPGRADE` when COARSE is granted and FINE is requested;
  - `LOCATION_TWO_BUTTON_FINE_HIGHLIGHT` or `LOCATION_TWO_BUTTON_COARSE_HIGHLIGHT` when neither is granted;
  - `LOCATION_COARSE_ONLY` when only COARSE is requested.
  
  **[src]** — [LocationGrantBehavior.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/grantPermissions/LocationGrantBehavior.kt)
- **Background location**: on 30+, "If you request a foreground location permission and the background location permission at the same time, the system ignores the request and doesn't grant your app either permission." Request foreground first and background later. **[doc]** — [Request location permissions at runtime](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)
- `BackgroundGrantBehavior` (for apps targeting at or above the split SDK) **[src]** — [BackgroundGrantBehavior.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/grantPermissions/BackgroundGrantBehavior.kt):
  - background-only request with foreground granted → `NO_UI_SETTINGS_REDIRECT` (Settings page);
  - foreground+background requested together → `NO_UI_REJECT_ALL_GROUPS` (logs "background permissions must be requested alone after foreground permissions are already granted");
  - background requested while foreground not granted → rejected.
  
  Apps targeting below the split SDK get in-dialog prompts instead: `SETTINGS_LINK_FOR_BG`, `UPGRADE_SETTINGS_LINK`, and the "keep while-in-use" deny variants `NO_UPGRADE*`.
- On the Settings redirect for background permission, if the user returns **without interacting**, the controller counts it against a rate limit. It sets `USER_FIXED` if the background permission was already `USER_SET`, otherwise `USER_SET`. Repeated ignored redirects therefore become permanent. **[src]** — [GrantPermissionsViewModel.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/GrantPermissionsViewModel.kt)
- `ACCESS_BACKGROUND_LOCATION` SSRPR always returns true for targetSdk ≥ 30 when requestable (compat change 147316723). **[src]** — [PermissionService.kt](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/permission/java/com/android/server/permission/access/permission/PermissionService.kt)
- **Selected Photos Access (Android 14 / API 34)** **[doc]** — [Partial photo and video access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access):
  - Declare `READ_MEDIA_VISUAL_USER_SELECTED` and request it together with `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` on 34+.
  - Full = IMAGES or VIDEO granted (33+). Partial = only `READ_MEDIA_VISUAL_USER_SELECTED` granted (34+). Legacy full = `READ_EXTERNAL_STORAGE` (≤ 32).
  - To let the user pick more items, re-request the same set; the system shows the reselection dialog. The docs advise showing an in-app button first.
  - Selection grants are temporary ("Treat URI access as temporary"). The grant can change between `onStart` and `onResume`, so refresh on `onResume`.
  - The requested types filter what is selectable (images only, video only, or both).
  - Apps that do not declare the permission get **compatibility mode**: the READ_MEDIA_* permissions are granted for the session only (like one-time) and revoked after backgrounding. Re-request them to reselect.
  - `MediaStore.QUERY_ARG_LATEST_SELECTION_ONLY` returns only the latest selection on Android 15+ and on Android 14 with extension version 12.
  - The behavior applies when targetSdk ≥ 34, or targetSdk 33 if the app declares the new permission.
- PermissionController storage logic for apps that support the picker prompt **[src]** — [StorageGrantBehavior.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/grantPermissions/StorageGrantBehavior.kt):
  - requesting *only* `READ_MEDIA_VISUAL_USER_SELECTED` → `NO_UI_REJECT_THIS_GROUP`;
  - USER_SELECTED granted *and* user-fixed → `NO_UI_PHOTO_PICKER_REDIRECT` (goes straight to the picker);
  - USER_SELECTED granted → `SELECT_MORE_PHOTOS` prompt, whose deny button is `DONT_SELECT_MORE`;
  - otherwise → `SELECT_PHOTOS`;
  - "Fully granted" = any non-partial permission granted.
- Choosing "Select photos" opens the photo picker. When the picker returns, a selection becomes `GRANTED_USER_SELECTED` and **no selection becomes `CANCELED`** (no flag change). In compat mode (USER_SELECTED implicit), the controller grants `READ_MEDIA_VISUAL_USER_SELECTED` normally and grants the other READ_MEDIA_* as **one-time and without app-ops**. **[src]** — [GrantPermissionsViewModel.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/GrantPermissionsViewModel.kt); [GrantPermissionsActivity.java](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/GrantPermissionsActivity.java)

### Inferences
- **[inf] Status derivation for partial states:**
  - **Location.** `FINE` granted → Granted(precise). `COARSE` granted and not `FINE` → Granted(approximate), a "partial" state. Background → `ACCESS_BACKGROUND_LOCATION` granted → Granted(always); otherwise "foreground only".
  - **Photos (34+).** IMAGES or VIDEO granted → Granted(full). Only USER_SELECTED granted → **Limited**. None → Denied or NotDetermined.
  - In the Limited state SSRPR for READ_MEDIA_IMAGES behaves per its own flags. Re-requesting always shows the reselection UI (`SELECT_MORE_PHOTOS`) unless USER_SELECTED is user-fixed, in which case the picker opens directly. "Limited" should therefore never be reported as DeniedPermanently.
- **[inf] Approximate-to-precise upgrade on 31+.** Only FINE can be USER_FIXED while COARSE stays granted. The LocationGrantBehavior comment "If the location group is user fixed but ACCESS_COARSE_LOCATION is not, then ACCESS_FINE_LOCATION must be user fixed" supports this. A "precise permanently denied while approximate granted" state is possible and should map to Granted(approximate) plus a "cannot upgrade" flag.
- **[inf] Background location API.** Expose it as a separate permission whose request requires foreground to be Granted first. On 30+ the "request" is a Settings redirect whose result is read on return (via the registry callback plus a re-check). `PackageManager.getBackgroundPermissionOptionLabel()` (API 30) gives the localized "Allow all the time" label for rationale text; I did not re-verify this in this session.

### Gaps
- I did not verify how long a `READ_MEDIA_VISUAL_USER_SELECTED` grant (as opposed to the URI access) persists across app restarts. The docs say only that URI access "expires eventually".
- I did not verify whether the Android 14 reselection dialog on 34+ also appears on 33-target apps that declare USER_SELECTED.

---

## 5. Opening Settings, special-access intents, detecting the result on return, and process kill on revoke

### Takeaway
No Settings intent returns a structured result. `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` (with a `package:` URI) is the only one documented to set `RESULT_OK` / `RESULT_CANCELED`. The documented pattern is: launch the intent, then re-check in `onResume()`.

Revoking any runtime permission while the app is alive kills the app's process. The library must therefore assume it may not exist when the user returns from Settings after a revoke. Returning after a *grant* does not kill the process.

### Cited Findings
- Special permissions: "the user must grant special permissions from the Special App Access page … Apps can send users there using an intent … After the user returns to the app, the app can check if the permission has been granted in the `onResume()` function." **[doc]** — [Request special permissions](https://developer.android.com/training/permissions/requesting-special)
- Intent contracts as documented in `Settings.java` **[src/javadoc]** — [Settings.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/provider/Settings.java):
  - `ACTION_APPLICATION_DETAILS_SETTINGS`: data URI `package:<pkg>`. "In some cases, a matching Activity may not exist."
  - `ACTION_APP_NOTIFICATION_SETTINGS`: extra `EXTRA_APP_PACKAGE`.
  - `ACTION_CHANNEL_NOTIFICATION_SETTINGS`: extras `EXTRA_APP_PACKAGE` + `EXTRA_CHANNEL_ID`.
  - `ACTION_MANAGE_OVERLAY_PERMISSION`: a `package:` URI is honored only **before Android R**; on R+ it opens the app list.
  - `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`: optional `package:` URI. "When a package data uri is passed as input, the activity result is set to RESULT_OK if the permission was granted to the app. Otherwise … RESULT_CANCELED."
  - `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`: data URI **must** be `package:<pkg>`.
  - `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`: data URI must specify the package.
  - `ACTION_MANAGE_UNKNOWN_APP_SOURCES`: optional `package:` URI.
  - `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: `package:` URI required. The Javadoc notes that most apps should not use it.
- When `SCHEDULE_EXACT_ALARM` is **granted**, the system sends `AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` (grant only). When it is **revoked**, "your app stops, and all future exact alarms are canceled", so `canScheduleExactAlarms()` "stays valid for the entire lifecycle of your app." **[doc]** — [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms/schedule)
- Process kill on revoke: "As with any permission, if the user revokes your app's one-time permission, your app's process terminates." Downgrading precise to approximate restarts the process. `revokeSelfPermissionOnKill()` (API 33) "kills all processes associated with your app's UID", at a time the system chooses. **[doc]** — [Request runtime permissions](https://developer.android.com/training/permissions/requesting); [Location runtime](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)
- Accompanist's ON_RESUME refresh only re-checks when the current status is not `Granted`, with the comment: "We don't check if the permission was denied as that triggers a process restart." **[src]** — [Accompanist PermissionsUtil.kt](https://github.com/google/accompanist/blob/main/permissions/src/main/java/com/google/accompanist/permissions/PermissionsUtil.kt)
- The official guide discourages steering users to Settings: "respect the user's decision. Don't link to system settings in an effort to convince the user to change their decision" (comment in the `onRequestPermissionsResult` sample). **[doc]** — [Request runtime permissions](https://developer.android.com/training/permissions/requesting)

### Inferences
- **[inf]** The `openSettings()` API in the core should be fire-and-forget. One option is to launch via the registry's `StartActivityForResult` and treat *any* return as "re-check now". The result code carries no meaning except for exact alarm. Always fall back: if `resolveActivity` finds nothing, use `ACTION_APPLICATION_DETAILS_SETTINGS`, then `Settings.ACTION_SETTINGS`.
- **[inf]** Because a revoke kills the process, a Settings round-trip ends in one of two ways. Either the same process resumes (grant or no change), and an ON_RESUME re-check is enough. Or the process is recreated, the activity is restored from saved state, and the status is recomputed at init. Either way, the status must be derived from a fresh check, never from cached memory.

### Gaps
- `ACTION_APP_NOTIFICATION_SETTINGS` and `ACTION_CHANNEL_NOTIFICATION_SETTINGS` were added in API 26. On API 24–25 apps commonly fall back to `ACTION_APPLICATION_DETAILS_SETTINGS`. This is not verified in this session.
- I did not verify whether toggling notifications *off* in Settings kills the process. It is not a runtime-permission revoke on < 33; on 33+ `POST_NOTIFICATIONS` is a runtime permission, so a revoke should kill the process like any other.

---

## 6. Observing changes: no broadcast; ON_RESUME re-check; Compose patterns

### Takeaway
There is no public broadcast or callback for runtime-permission changes to your own app. The only special-access exception is the exact-alarm *grant* broadcast. The standard approach is to re-check on `Lifecycle.Event.ON_RESUME`; Accompanist does exactly this with a `LifecycleEventObserver` inside a `DisposableEffect`.

### Cited Findings
- Accompanist `PermissionLifecycleCheckerEffect(permissionState, lifecycleEvent = ON_RESUME)` works as follows. A `LifecycleEventObserver` calls `refreshPermissionStatus()` on that event if the status is not Granted. It is attached with `DisposableEffect(lifecycle, observer) { lifecycle.addObserver(...); onDispose { removeObserver } }`, using `androidx.lifecycle.compose.LocalLifecycleOwner`. **[src]** — [Accompanist PermissionsUtil.kt](https://github.com/google/accompanist/blob/main/permissions/src/main/java/com/google/accompanist/permissions/PermissionsUtil.kt)
- The docs say grant state "can be changed between the `onStart` and `onResume` app lifecycle callbacks, as the user can change the access in the settings without closing your app", and recommend refreshing results in `onResume`. **[doc]** — [Partial photo and video access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)
- `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` is sent on grant of `SCHEDULE_EXACT_ALARM`. **[doc]** — [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms/schedule)

### Inferences
- **[inf] Compose-free core design.** Expose `fun status(p): PermissionStatus` (cheap and synchronous) and `fun statusFlow(p): Flow<PermissionStatus>`. Back the flow with `ProcessLifecycleOwner` ON_START, or per-Activity ON_RESUME via `ActivityLifecycleCallbacks.onActivityResumed`, plus explicit refreshes after requests. In the Compose module, `LifecycleResumeEffect { refresh(); onPauseOrDispose { } }` (lifecycle-runtime-compose 2.7+) or Accompanist's `DisposableEffect` pattern re-reads status into a `mutableStateOf`.
- **[inf]** Re-checking even when Granted is harmless (Accompanist's comment only notes that a revoke restarts the process). The KMP library can re-check unconditionally. The cost is one Binder call per permission.
- **[inf]** `AppOpsManager.startWatchingMode` can watch app-op changes for some ops (for example `OPSTR_SYSTEM_ALERT_WINDOW`). It is not a general permission-change channel. Not verified here.

### Gaps
- I found no public API (as of API 37) that notifies an app of its own runtime-permission changes. `PackageManager.addOnPermissionsChangeListener` is `@SystemApi` and needs `OBSERVE_GRANT_REVOKE_PERMISSIONS`, which is from platform knowledge and not re-verified.

---

## 7. Version-specific behavior: Android 13 notifications, Android 14 selected photos, Android 16 / 17 changes

### Takeaway
- **Android 13:** `POST_NOTIFICATIONS` is runtime. Apps targeting ≤ 32 get a system-triggered prompt at first activity launch after a channel exists, and only once.
- **Android 14:** Selected Photos Access, covered in §4.
- **Android 16:** Granular health permissions replace `BODY_SENSORS` for targetSdk 36.
- **Android 17:** `ACCESS_LOCAL_NETWORK` becomes a mandatory runtime permission in the NEARBY_DEVICES group for targetSdk 37. A system Contact Picker arrives, and a Jetpack "location button" provides session precise location (Play requires it for session-only location on targetSdk 37).
- I found no documented change to SSRPR or the result APIs in 16 or 17.

### Cited Findings
- **POST_NOTIFICATIONS (API 33)** **[doc]** — [Notification runtime permission](https://developer.android.com/develop/ui/views/notifications/notification-permission):
  - New installs have notifications off by default.
  - targetSdk ≥ 33: the app controls the timing.
  - targetSdk ≤ 32: "the system shows the permission dialog the first time your app starts an activity after you create a notification channel, or when your app starts an activity and then creates its first notification channel."
  - "If your app targets 12L or lower and the user taps Don't allow, even just once, they aren't prompted again until they uninstall and reinstall your app, or you update your app to target Android 13 or higher."
  - On OS upgrade the permission is pre-granted for eligible apps (an existing channel, and not disabled by the user).
  - Swiping the dialog away leaves the state unchanged.
  - Exempt: media-session notifications, and `CallStyle` for self-managed call apps.
  - adb recipes use `pm revoke`, `pm clear-permission-flags … user-set` / `user-fixed`, and `pm set-permission-flags`.
- PermissionController `NotificationGrantBehavior`: for targetSdk < 33, an app-initiated request yields `NO_UI_FILTER_THIS_GROUP` (pre-T apps "cannot manually request Notifications"). A system-triggered prompt is not shown again once `isUserSet`. **[src]** — [NotificationGrantBehavior.kt](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/model/grantPermissions/NotificationGrantBehavior.kt)
- **Android 16 (API 36)**: apps targeting 36 use granular `android.permissions.health.*` permissions (for example `READ_HEART_RATE`, and `READ_HEALTH_DATA_IN_BACKGROUND` in place of `BODY_SENSORS_BACKGROUND`) and must declare a privacy-policy activity. Android 16 also let apps opt in to local-network permission. **[doc, via search summary of the official page]** — [Android 16 behavior changes (targeting 16)](https://developer.android.com/about/versions/16/behavior-changes-16)
- **Android 17 (API 37)** **[doc]** — [Android 17 behavior changes (targeting 17)](https://developer.android.com/about/versions/17/behavior-changes-17):
  - New runtime permission `ACCESS_LOCAL_NETWORK`, mandatory for targetSdk 37.
  - "Because this falls under the existing `NEARBY_DEVICES` permission group, users who have already granted other `NEARBY_DEVICES` permissions aren't prompted again." This is the group auto-grant path in §3.
  - Alternatively, use system device pickers and skip the prompt.
- **Android 17 Contact Picker**: a permission-free alternative to `READ_CONTACTS`. The user selects contacts and fields, and the app gets read access only to those. **[doc]** — [Android 17 features](https://developer.android.com/about/versions/17/features)
- **Location button** (Jetpack `androidx.core.locationbutton`, experimental 1.0.0-alpha01):
  - A system-rendered composable `LocationButton(onPermissionResult = { isGranted -> … })` grants *session-scoped precise location*.
  - It requires `USE_LOCATION_BUTTON` plus the COARSE/FINE declarations. Optionally declare `android:usesPermissionFlags="onlyForLocationButton"` on FINE, which forces precise access through the button.
  - On Android 16 and lower it falls back to the standard prompt.
  - Play policy requires it for apps targeting 17 whose features need only session-based location.
  - **[doc]** — [Location button](https://developer.android.com/guide/topics/permissions/private-alternatives/location-button)
- I found nothing permission-related among Android 17 behavior changes for all apps, apart from SMS OTP delays and implicit URI-grant restrictions planned for Android 18. **[doc]** — [Android 17 behavior changes (all apps)](https://developer.android.com/about/versions/17/behavior-changes-all)
- Platform `Activity` now has `deviceId` overloads of `requestPermissions`, `onRequestPermissionsResult` and `shouldShowRequestPermissionRationale` (`@FlaggedApi(FLAG_DEVICE_AWARE_PERMISSION_APIS_ENABLED)`), plus `EXTRA_REQUEST_PERMISSIONS_DEVICE_ID`. These cover virtual devices; the primary device is `DEVICE_ID_DEFAULT`. **[src]** — [Activity.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/app/Activity.java)
- The permission dialog has a "permission rationale" link path (`LINKED_TO_PERMISSION_RATIONALE`, `showPermissionRationaleActivity`) in PermissionController. This is the Android 14+ data-sharing rationale for location. **[src]** — [GrantPermissionsActivity.java](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/src/com/android/permissioncontroller/permission/ui/GrantPermissionsActivity.java)

### Inferences
- **[inf]** For a KMP library, Android 17 adds:
  - a new permission constant, `ACCESS_LOCAL_NETWORK`, to map only when targetSdk ≥ 37 and SDK_INT ≥ 37; on lower versions report Granted, because there is no gate;
  - an optional "contact picker" or "location button" path that sits outside the permission model. These are better offered as separate APIs than as permission states.
- **[inf]** The location button's grant is session-scoped. Reading `checkSelfPermission(FINE)` afterwards probably reports granted for the session, like a one-time grant. The docs do not state this.

### Gaps
- I did not fetch the Android 16 behavior-changes page in full; the health-permission facts come from the search summary of that official page. I found no statement of Android 16 changes to the grant dialog itself.
- The location button's effect on `checkSelfPermission` and SSRPR, and the exact session lifetime, are not documented on the page I read.
- I did not determine whether `ACCESS_LOCAL_NETWORK` is auto-granted to apps targeting ≤ 36 on Android 17 devices. The page says enforcement is "mandatory for apps that target Android 17".

---

## 8. Testing: GrantPermissionRule, UiAutomator, Robolectric, adb pm commands

### Takeaway
- **Instrumented tests:** `GrantPermissionRule` can only grant (never revoke within a run). Use `UiAutomation.grantRuntimePermission` / `revokeRuntimePermission` (API 28+) or `adb shell pm grant/revoke`, plus `pm clear-permission-flags … user-set user-fixed`, to reset the NotDetermined state.
- **Robolectric:** shadows let you grant or deny, record the last request (`ShadowActivity.getLastRequestedPermission()`) and fake SSRPR (`ShadowPackageManager.setShouldShowRequestPermissionRationale`). The result callback must be driven manually.

### Cited Findings
- `GrantPermissionRule` "allows granting of runtime permissions on Android M (API 23) and above … There is no way of revoking a permission after it was granted. Attempting to do so will crash the Instrumentation process." It auto-adds `READ_EXTERNAL_STORAGE` when `WRITE_EXTERNAL_STORAGE` is requested. For API ≥ 28 it suggests `UiAutomation#grantRuntimePermission(String, String)` instead. **[src]** — [GrantPermissionRule.java](https://github.com/android/android-test/blob/main/runner/rules/java/androidx/test/rule/GrantPermissionRule.java)
- adb commands (from the docs):
  - `adb shell dumpsys package PKG` shows `granted=` and `flags=[USER_SET|USER_FIXED…]`;
  - `adb shell pm clear-permission-flags PKG PERM user-set user-fixed` resets to NotDetermined;
  - `adb shell install -g APK` grants all runtime permissions at install;
  - the notification-permission page also uses `pm set-permission-flags`.
  
  **[doc]** — [Request runtime permissions](https://developer.android.com/training/permissions/requesting); [Notification runtime permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- `pm help` on an attached Samsung device running API 31 lists:
  - `grant [--user USER_ID] PACKAGE PERMISSION`;
  - `revoke …` ("must be declared as used in the app's manifest, be runtime permissions (protection level dangerous), and the app targeting SDK greater than Lollipop MR1");
  - `reset-permissions` ("Revert all runtime permissions to their default state");
  - `install -g`.
  
  `set-permission-flags` / `clear-permission-flags` were **not listed in `pm help` on that device**, even though the docs use them. **[obs]** — local `adb shell pm help` on SDK 31 (Dec 10, 2026)
- Robolectric **[src]**:
  - `ShadowInstrumentation` has `grantPermissions(String...)` and `denyPermissions(String...)`, with pid/uid/deviceId overloads. These are exposed through `ShadowApplication` / `ShadowContextWrapper` as `shadowOf(app).grantPermissions(...)` / `denyPermissions(...)`. — [ShadowInstrumentation.java](https://github.com/robolectric/robolectric/blob/master/shadows/framework/src/main/java/org/robolectric/shadows/ShadowInstrumentation.java)
  - `ShadowActivity.getLastRequestedPermission()` returns a `PermissionsRequest(requestedPermissions, requestCode, deviceId)`. — [ShadowActivity.java](https://github.com/robolectric/robolectric/blob/master/shadows/framework/src/main/java/org/robolectric/shadows/ShadowActivity.java)
  - SSRPR returns the value from `ShadowPackageManager.setShouldShowRequestPermissionRationale(permission, show)`, default `false`. — [ShadowPackageManager.java](https://github.com/robolectric/robolectric/blob/master/shadows/framework/src/main/java/org/robolectric/shadows/ShadowPackageManager.java); [ShadowApplicationPackageManager.java](https://github.com/robolectric/robolectric/blob/master/shadows/framework/src/main/java/org/robolectric/shadows/ShadowApplicationPackageManager.java)
  - The Robolectric 4.12 Javadoc lists `grantPermissions` on ShadowActivity (inherited) and the `ShadowActivity.PermissionsRequest` class. — [Robolectric ShadowActivity javadoc 4.12](https://robolectric.org/javadoc/4.12/org/robolectric/shadows/ShadowActivity.html)
- For deterministic tests of contract-based code, `ActivityResultRegistry` is abstract with `onLaunch(requestCode, contract, input, options)`. A test registry can override `onLaunch` to call `dispatchResult(requestCode, fakeResult)`. **[src]** — [ActivityResultRegistry.kt](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/activity/activity/src/main/java/androidx/activity/result/ActivityResultRegistry.kt)

### Inferences
- **[inf] Robolectric (`androidHostTest`) unit tests for the core:**
  - inject an `ActivityResultRegistry` (or a "PermissionRequester" interface), and use the test registry to deliver `{perm: true/false}` maps;
  - set SSRPR with `shadowOf(app.packageManager).setShouldShowRequestPermissionRationale`;
  - set grant state with `shadowOf(app).grantPermissions/denyPermissions`.
  
  This covers the state machine in §3 without UI. Robolectric does not emulate the PermissionController's flag transitions, so the test must script SSRPR before and after each step.
- **[inf] Device tests (UiAutomator).** The dialog belongs to the PermissionController package (`com.google.android.permissioncontroller` on GMS devices, `com.android.permissioncontroller` on AOSP). Button resource IDs such as `permission_allow_button`, `permission_deny_button`, `permission_deny_and_dont_ask_again_button`, `permission_allow_foreground_only_button` and `permission_allow_one_time_button` are internal and vary by version and OEM. Before each test, run `pm revoke` plus `pm clear-permission-flags … user-set user-fixed`. A `revoke` kills the app's process, so run it before launching the activity, not mid-test.
- **[inf]** `pm reset-permissions` resets *all* apps' runtime permissions on the device. Prefer per-package `revoke` and `clear-permission-flags`.

### Gaps
- I did not read the `GrantPermissionsActivity` layout to confirm UiAutomator resource IDs; the IDs above are from community knowledge.
- `clear-permission-flags` did not appear in `pm help` on the API 31 device. I did not test whether the command still works there, since that would modify device state.
