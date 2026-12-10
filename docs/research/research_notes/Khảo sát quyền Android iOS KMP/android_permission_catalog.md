# Android permission catalog, API 23 to API 37 (for a cross-platform permission library, minSdk 24 / compileSdk 37)

Research date: 2026-12-10. Source key used in the tables below (all claims trace to one of these):

- **[SDK]** Android SDK `platforms/android-37.2/data/api-versions.xml` (the official machine-readable "since / deprecated" index shipped with the SDK; read locally on this machine, path `~/Library/Android/sdk/platforms/android-37.2/data/api-versions.xml`). Gives the exact API level each constant/method was added.
- **[REF]** [Manifest.permission reference](https://developer.android.com/reference/android/Manifest.permission) (protection levels, hard-restricted notes).
- **[AOSP]** [AOSP frameworks/base core/res/AndroidManifest.xml, main branch](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/AndroidManifest.xml) (protectionLevel, permissionFlags such as `hardRestricted`, `softRestricted`, `costsMoney`, `instant`). Note: AOSP `main` lags the shipped release; it does not contain any API 36.1+ / 37 permission (ACCESS_LOCAL_NETWORK, USE_LOCATION_BUTTON, etc. are absent), so for those the [REF] page is the source.
- **[B14]** [Android 14 behavior changes (target 34)](https://developer.android.com/about/versions/14/behavior-changes-14)
- **[B15]** [Android 15 behavior changes (target 35)](https://developer.android.com/about/versions/15/behavior-changes-15)
- **[B16]** [Android 16 behavior changes (target 36)](https://developer.android.com/about/versions/16/behavior-changes-16)
- **[B16all]** [Android 16 behavior changes, all apps](https://developer.android.com/about/versions/16/behavior-changes-all)
- **[B17]** [Android 17 behavior changes (target 37)](https://developer.android.com/about/versions/17/behavior-changes-17)
- **[B17all]** [Android 17 behavior changes, all apps](https://developer.android.com/about/versions/17/behavior-changes-all)
- **[F17]** [Android 17 features](https://developer.android.com/about/versions/17/features)
- **[LNP]** [Local network permission guide](https://developer.android.com/privacy-and-security/local-network-permission)
- **[NOTIF]** [Notification runtime permission guide](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- **[REQ]** [Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- **[SPECIAL]** [Request special permissions](https://developer.android.com/training/permissions/requesting-special)
- **[LOC]** [Location permissions](https://developer.android.com/develop/sensors-and-location/location/permissions)
- **[LOCBG]** [Background location](https://developer.android.com/develop/sensors-and-location/location/permissions/background)
- **[BT]** [Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions)
- **[ALARM]** [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms)

---

## Q1. All dangerous / runtime permissions, groups, API levels, and what is new in Android 15, 16, 17

### Takeaway
The current platform (API 37.2 SDK) defines 43 permissions with protection level `dangerous`; four arrived after API 33: `READ_MEDIA_VISUAL_USER_SELECTED` (34), `RANGING` (36), `ACCESS_LOCAL_NETWORK` (37.0), plus Health Connect-style `android.permission.health.*` permissions that replace `BODY_SENSORS` for apps targeting 36. Android 15 added no new runtime permission; Android 16 added `RANGING` and the health-permission migration; Android 17 added `ACCESS_LOCAL_NETWORK` (enforced for target 37) and two permission-free alternatives (location button, contacts picker).

### Cited Findings

**Authoritative list of all `dangerous` permissions on the current reference page** — [REF] lists exactly these 43 as "Protection level: dangerous": ACCEPT_HANDOVER, ACCESS_BACKGROUND_LOCATION, ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION, ACCESS_LOCAL_NETWORK, ACCESS_MEDIA_LOCATION, ACTIVITY_RECOGNITION, ADD_VOICEMAIL, ANSWER_PHONE_CALLS, BLUETOOTH_ADVERTISE, BLUETOOTH_CONNECT, BLUETOOTH_SCAN, BODY_SENSORS, BODY_SENSORS_BACKGROUND, CALL_PHONE, CAMERA, GET_ACCOUNTS, NEARBY_WIFI_DEVICES, POST_NOTIFICATIONS, PROCESS_OUTGOING_CALLS, RANGING, READ_CALENDAR, READ_CALL_LOG, READ_CONTACTS, READ_MEDIA_AUDIO, READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED, READ_PHONE_NUMBERS, READ_PHONE_STATE, READ_SMS, RECEIVE_MMS, RECEIVE_SMS, RECEIVE_WAP_PUSH, RECORD_AUDIO, SEND_SMS, USE_SIP, UWB_RANGING, WRITE_CALENDAR, WRITE_CALL_LOG, WRITE_CONTACTS, WRITE_EXTERNAL_STORAGE (READ_EXTERNAL_STORAGE is listed as dangerous in [AOSP] but its [REF] entry has no protection line, only the "no effect from API 33" note) — [REF](https://developer.android.com/reference/android/Manifest.permission); [AOSP](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/AndroidManifest.xml)

**Master table of runtime (dangerous) permissions.** "Added" = API level the constant exists from [SDK]; constants with no "since" in the SDK index exist since API 1. Flags are from [AOSP] `permissionFlags` / protectionLevel. "Group" uses the `Manifest.permission_group` names whose "since" levels come from [SDK] (`CALENDAR`, `CAMERA`, `CONTACTS`, `LOCATION`, `MICROPHONE`, `PHONE`, `SENSORS`, `SMS`, `STORAGE` exist pre-23; `CALL_LOG` 28; `ACTIVITY_RECOGNITION` 29; `NEARBY_DEVICES` 31; `NOTIFICATIONS`, `READ_MEDIA_AURAL`, `READ_MEDIA_VISUAL` 33). In [AOSP] every platform permission now carries `permissionGroup="android.permission-group.UNDEFINED"`; the real grouping lives in the PermissionController module, so group assignments marked (g) are not confirmed by a fetched source in this session (see Gaps).

| Permission (`android.permission.*`) | Added (API) [SDK] | Protection / flags [AOSP]/[REF] | Group | Behaviour on older versions / notes |
|---|---|---|---|---|
| READ_CALENDAR / WRITE_CALENDAR | 1 | dangerous | CALENDAR (g) | Runtime since 23. |
| CAMERA | 1 | dangerous\|instant | CAMERA | [REF]: declaring it implicitly adds `uses-feature` for camera features unless overridden. One-time "Only this time" grant since 30 [REQ]. |
| READ_CONTACTS / WRITE_CONTACTS | 1 | dangerous | CONTACTS (g) | API 37: contacts picker is a permission-free alternative [F17]; target 37 restricts PII columns and enforces strict SQL on `ContactsContract.Data` when READ_CONTACTS is not held [B17]. |
| GET_ACCOUNTS | 1 | dangerous | CONTACTS (g) | [REF]: from API 23, apps sharing the authenticator's signature don't need it. |
| ACCESS_FINE_LOCATION | 1 | dangerous\|instant | LOCATION | [LOC]: precise (~50 m). If user grants approximate only, app gets approximate regardless of what it declares. One-time grant since 30 [REQ]. |
| ACCESS_COARSE_LOCATION | 1 | dangerous\|instant | LOCATION | [LOC]: approximate (~3 km²); "Always include this permission" in the manifest snippet. |
| ACCESS_BACKGROUND_LOCATION | 29 | dangerous\|instant, **hardRestricted** | LOCATION | [REQ]/[LOC]: before 29, foreground grant implicitly includes background. [REF]: must be requested alongside COARSE or FINE; by itself gives nothing. [LOCBG]: on 29 the dialog has "Allow all the time"; on 30+ dialog lacks it, user must enable on a Settings page; `PackageManager.getBackgroundPermissionOptionLabel()` (API 30 [SDK]) returns the localized label. |
| ACCESS_MEDIA_LOCATION | 29 | dangerous | STORAGE / READ_MEDIA_VISUAL (g) | Gates EXIF location in shared media [REF]. |
| RECORD_AUDIO | 1 | dangerous\|instant | MICROPHONE | One-time grant since 30 [REQ]. |
| READ_PHONE_STATE | 1 | dangerous | PHONE (g) | |
| READ_PHONE_NUMBERS | 26 | dangerous\|instant | PHONE (g) | |
| CALL_PHONE | 1 | dangerous, **costsMoney** | PHONE (g) | [REF]: also allows carrier MMI codes. |
| ANSWER_PHONE_CALLS | 26 | dangerous\|runtime | PHONE (g) | |
| ADD_VOICEMAIL | 14 | dangerous | PHONE (g) | Constant value is `com.android.voicemail.permission.ADD_VOICEMAIL` [REF]. |
| USE_SIP | 9 | dangerous | PHONE (g) | |
| ACCEPT_HANDOVER | 28 | dangerous | PHONE (g) | [REF]: for `TelecomManager.acceptHandover`. |
| READ_CALL_LOG / WRITE_CALL_LOG | 16 | dangerous, **hardRestricted** | CALL_LOG (group since 28) | [REQ]: Play requires default-handler role before requesting call log / SMS permissions. |
| PROCESS_OUTGOING_CALLS | 1, deprecated 29 | dangerous, **hardRestricted** | CALL_LOG (g) | [REF]: use `CallRedirectionService` instead. |
| SEND_SMS | 1 | dangerous, **costsMoney\|hardRestricted** | SMS | |
| RECEIVE_SMS / READ_SMS / RECEIVE_MMS / RECEIVE_WAP_PUSH | 1 | dangerous, **hardRestricted** | SMS | API 37 all apps: WebOTP-format SMS withheld 3 h from non-intended apps; target 37: standard OTP SMS withheld 3 h for most apps [B17all]/[B17]. |
| BODY_SENSORS | 20 | dangerous | SENSORS | Target 36: APIs that needed BODY_SENSORS now need granular `android.permission.health.*` (e.g. `READ_HEART_RATE`) [B16]. SDK index shows no `deprecated` attribute on BODY_SENSORS [SDK]. |
| BODY_SENSORS_BACKGROUND | 33 | dangerous, **hardRestricted** | SENSORS | [REF]: must be requested with BODY_SENSORS. Target 36: replaced by `READ_HEALTH_DATA_IN_BACKGROUND` [B16]. |
| `android.permission.health.READ_HEART_RATE`, `READ_OXYGEN_SATURATION`, `READ_SKIN_TEMPERATURE`, `READ_HEALTH_DATA_IN_BACKGROUND` (constants on `android.health.connect.HealthPermissions`) | class 34; READ_SKIN_TEMPERATURE / READ_HEALTH_DATA_IN_BACKGROUND / READ_HEALTH_DATA_HISTORY 35 (also SDK-extension 13 on 34) [SDK] | (health permissions; protection not read this session) | Health / Fitness | [B16]: for target 36, Heart Rate / SpO2 / Skin Temperature while-in-use use the granular permission; background use `READ_HEALTH_DATA_IN_BACKGROUND`; `FOREGROUND_SERVICE_TYPE_HEALTH` needs the health permission instead of BODY_SENSORS; mobile apps must declare a privacy-policy rationale activity or "the permission being revoked". |
| ACTIVITY_RECOGNITION | 29 | dangerous\|instant | ACTIVITY_RECOGNITION | |
| READ_EXTERNAL_STORAGE | 16 | dangerous, **softRestricted\|immutablyRestricted** | STORAGE | [REF]: "Starting in API level 33, this permission has no effect"; from 29 not needed for own app-specific dirs or own MediaStore files. Convention: `maxSdkVersion="32"`. |
| WRITE_EXTERNAL_STORAGE | 4 | dangerous, **softRestricted\|immutablyRestricted** | STORAGE | [REF]: "If your app targets Build.VERSION_CODES.R or higher, this permission has no effect." Convention: `maxSdkVersion="29"` (or 28 if not using legacy storage). |
| READ_MEDIA_IMAGES / READ_MEDIA_VIDEO | 33 | dangerous | READ_MEDIA_VISUAL (33) (g) | Target 34: partial "Selected photos" access [B14]. |
| READ_MEDIA_AUDIO | 33 | dangerous | READ_MEDIA_AURAL (33) (g) | |
| READ_MEDIA_VISUAL_USER_SELECTED | 34 | dangerous | READ_MEDIA_VISUAL (g) | [REF]: auto-added to the manifest if the app requests READ_MEDIA_IMAGES/VIDEO or ACCESS_MEDIA_LOCATION "regardless of target SDK"; if the app doesn't request it, the dialog returns PERMISSION_GRANTED for IMAGES/VIDEO but access is limited to selection, "false grant state will persist until the app goes into the background". [B16]: target 36 on 16+, app-owned photos are pre-selected in the picker. |
| BLUETOOTH_SCAN / BLUETOOTH_CONNECT / BLUETOOTH_ADVERTISE | 31 | dangerous | NEARBY_DEVICES | [BT]: request shows a single "Nearby devices" prompt; legacy `BLUETOOTH`/`BLUETOOTH_ADMIN` (normal) declared with `maxSdkVersion="30"`; `BLUETOOTH_SCAN android:usesPermissionFlags="neverForLocation"` lets the app drop FINE location (FINE `maxSdkVersion="30"`), but "some BLE beacons are filtered from the scan results". Target ≤30: BLUETOOTH + ACCESS_FINE_LOCATION needed for scans; ACCESS_BACKGROUND_LOCATION for discovery from a service on 29/30. [B14]: target 34 enforces BLUETOOTH_CONNECT for `getProfileConnectionState()`. |
| UWB_RANGING | 31 | dangerous | NEARBY_DEVICES (g) | |
| NEARBY_WIFI_DEVICES | 33 | dangerous | NEARBY_DEVICES (g) | [B16]: in Android 16's opt-in local-network restriction, granting NEARBY_WIFI_DEVICES restored LAN access (now deprecated by ACCESS_LOCAL_NETWORK) [LNP]. |
| RANGING | 36 | dangerous; AOSP gates it behind feature flag `android.permission.flags.ranging_permission_enabled` | NEARBY_DEVICES (g) | [REF]: "Required to be able to range to devices using generic ranging module." |
| ACCESS_LOCAL_NETWORK | 37.0 | dangerous | NEARBY_DEVICES | [LNP]/[B17]: see Q5 split-permission details. |
| POST_NOTIFICATIONS | 33 | dangerous\|instant | NOTIFICATIONS (33) | See Q3. |

**Normal permissions that matter to a permission library (declare-only, auto-granted)** — `USE_FULL_SCREEN_INTENT` (29, normal\|appop; user-toggleable since 34), `USE_EXACT_ALARM` (33, normal), `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (23, normal), `ACCESS_NOTIFICATION_POLICY` (23, normal), `FOREGROUND_SERVICE` (28), the `FOREGROUND_SERVICE_*` type permissions (34; `MEDIA_PROCESSING` 35; normal\|instant, `SPECIAL_USE` normal\|appop\|instant), `MANAGE_OWN_CALLS` (26), `USE_BIOMETRIC` (28; `USE_FINGERPRINT` 23 deprecated 28), `RUN_USER_INITIATED_JOBS` (34), `DETECT_SCREEN_CAPTURE` (34), `DETECT_SCREEN_RECORDING` (35), `HIGH_SAMPLING_RATE_SENSORS` (31), `USE_LOCATION_BUTTON` (37.0, normal), `POST_PROMOTED_NOTIFICATIONS` (36.1, "normal\|appops", "required in addition to (not instead of) POST_NOTIFICATIONS") — [SDK]; [AOSP](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/AndroidManifest.xml); [REF](https://developer.android.com/reference/android/Manifest.permission)

**Restricted-permission semantics** — [REF] on ACCESS_BACKGROUND_LOCATION / BODY_SENSORS_BACKGROUND: "This is a hard restricted permission which cannot be held by an app until the installer on record allowlists the permission" (`PackageInstaller.SessionParams.setWhitelistedRestrictedPermissions`). [AOSP] also marks SMS (SEND/RECEIVE/READ_SMS, RECEIVE_MMS, RECEIVE_WAP_PUSH, READ_CELL_BROADCASTS), READ/WRITE_CALL_LOG, PROCESS_OUTGOING_CALLS as hardRestricted and READ/WRITE_EXTERNAL_STORAGE as softRestricted — [REF](https://developer.android.com/reference/android/Manifest.permission); [AOSP](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/AndroidManifest.xml)

**What actually shipped in 15 / 16 / 17 (verified):**
- Android 15 (35): no new dangerous permission in the SDK index; new normal permissions are `FOREGROUND_SERVICE_MEDIA_PROCESSING`, `DETECT_SCREEN_RECORDING`, `MEDIA_ROUTING_CONTROL` (role COMPANION_DEVICE_WATCH only) and health constants `READ_SKIN_TEMPERATURE` / `READ_HEALTH_DATA_IN_BACKGROUND` / `READ_HEALTH_DATA_HISTORY` — [SDK]; [REF](https://developer.android.com/reference/android/Manifest.permission)
- Android 16 (36): `RANGING` (dangerous) added; `BODY_SENSORS` → `android.permission.health.*` for target 36; local-network protection only opt-in via `adb shell am compat enable RESTRICT_LOCAL_NETWORK` — [SDK]; [B16](https://developer.android.com/about/versions/16/behavior-changes-16)
- Android 16 QPR2 (36.1): `POST_PROMOTED_NOTIFICATIONS` (normal|appops) — [SDK]; [REF](https://developer.android.com/reference/android/Manifest.permission). `NotificationManager.canPostPromotedNotifications()` is indexed as API 36 [SDK], and [NOTIF] says to check promotion permission "on Android 16 (API level 36) and higher" — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Android 17 (37.0): `ACCESS_LOCAL_NETWORK` runtime permission in NEARBY_DEVICES group, mandatory for target 37 — [B17](https://developer.android.com/about/versions/17/behavior-changes-17); [LNP](https://developer.android.com/privacy-and-security/local-network-permission). `USE_LOCATION_BUTTON` (normal; "grants temporary location permission when a user clicks the button"), API classes `android.app.permissionui.LocationButton*` (37.0) — [REF]; [SDK]. [LOC]: if an app targets 37 and only needs session-based location, "Google Play policy requires you to use the location button" — [LOC](https://developer.android.com/develop/sensors-and-location/location/permissions). Contacts picker (`android.provider.ContactsPickerSessionContract`, 37.0) as a "privacy-preserving alternative to the broad READ_CONTACTS permission" — [F17](https://developer.android.com/about/versions/17/features); [SDK]
- Android 17 QPR1/QPR2 (37.1 / 37.2): `ACCESS_HID` (37.1, internal\|appop), `MANAGE_CONTACTS` (37.2, signature\|preinstalled\|appop, "Intended to be used by a limited number of apps"), `QUERY_APP_USAGE` (37.2, internal\|role) — [SDK]; [REF](https://developer.android.com/reference/android/Manifest.permission)
- UWB DL-TDoA ranging on 17 needs ACCESS_FINE_LOCATION (+ ACCESS_BACKGROUND_LOCATION for background) — [F17](https://developer.android.com/about/versions/17/features)

### Inferences
- For a library with minSdk 24 the "runtime permission exists?" check must be API-gated: BLUETOOTH_* / UWB_RANGING (31), POST_NOTIFICATIONS / READ_MEDIA_* / NEARBY_WIFI_DEVICES / BODY_SENSORS_BACKGROUND (33), READ_MEDIA_VISUAL_USER_SELECTED (34), RANGING (36), ACCESS_LOCAL_NETWORK (37). Requesting an undefined permission on an older OS returns DENIED without UI, so the library should map these to a "not applicable / implicitly granted" state rather than "denied".
- Media access should be modeled as a tri-state (full / partial-selected / denied) on 34+: granted READ_MEDIA_VISUAL_USER_SELECTED with denied READ_MEDIA_IMAGES means "partial".
- Location should be modeled as {none, approximate, precise} × {foreground, background}.
- Android 17 status: the 17 docs carry no preview banner, the docs reference QPR2 "API level 37.2", and the local SDK ships `android-37.0` and `android-37.2` platforms; Android 17 is therefore treated as stable, with QPR2 SDK available by December 2026.

### Gaps
- Per-permission group membership (e.g., whether RANGING, UWB_RANGING, ACCESS_MEDIA_LOCATION, GET_ACCOUNTS belong to NEARBY_DEVICES / STORAGE / CONTACTS) was not read from PermissionController source this session; only Bluetooth and ACCESS_LOCAL_NETWORK → NEARBY_DEVICES are confirmed by docs ([BT], [LNP]). `PackageManager.getGroupOfPlatformPermission` / `getPlatformPermissionsForGroup` (API 31) could be used at runtime; not verified here.
- Protection level of `android.permission.health.*` permissions and whether `BODY_SENSORS` is formally deprecated in the 37 docs were not confirmed (SDK index shows no deprecation).
- The exact one-time ("Only this time") rule for ACCESS_LOCAL_NETWORK and RANGING was not documented in fetched pages.
- Scoped-storage specifics (`requestLegacyExternalStorage` on 29, `preserveLegacyExternalStorage` on 30) and the photo picker's backport to API 19+ via Google Play services were not re-fetched this session; treat as training knowledge to be verified.

---

## Q2. Special app access / appops (Settings screen instead of dialog): status check and Settings intent

### Takeaway
Special permissions have no dialog: the app must deep-link to a Settings page and re-check in `onResume()` with a permission-specific API, because `checkSelfPermission` is not reliable for appop-based grants. Each special access has its own status API and Settings action; the table below gives the API level of each from the SDK index.

### Cited Findings
- [SPECIAL]: users grant these from "Settings > Apps > Special app access"; "Unlike runtime permissions, there is no permission dialog"; check the result in `onResume()`; "use the custom access check functions for each special permission", e.g. `AlarmManager#canScheduleExactAlarms()` and `Environment#isExternalStorageManager()` — [SPECIAL](https://developer.android.com/training/permissions/requesting-special)

| Special access | Permission (protection) [AOSP]/[REF] | Status check (API) [SDK] | Settings action to open (API) [SDK] | Notes |
|---|---|---|---|---|
| Display over other apps | SYSTEM_ALERT_WINDOW (signature\|setup\|appop\|installer\|pre23\|development) | `Settings.canDrawOverlays(ctx)` (23) | `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` (23), data `package:<pkg>` | [B15]: target 35 needs a *visible* `TYPE_APPLICATION_OVERLAY` window before starting an FGS from background. |
| Modify system settings | WRITE_SETTINGS (signature\|preinstalled\|appop\|pre23\|role) | `Settings.System.canWrite(ctx)` (23) | `Settings.ACTION_MANAGE_WRITE_SETTINGS` (23) | |
| All files access | MANAGE_EXTERNAL_STORAGE (signature\|appop\|preinstalled), added 30 | `Environment.isExternalStorageManager()` (30) | `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` (30, per-app) / `ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION` (30, list) | [REF] WRITE_EXTERNAL_STORAGE note: file managers need allowlisting to request it. |
| Install unknown apps | REQUEST_INSTALL_PACKAGES (signature\|appop; [REF] says "signature"), 23 | `PackageManager.canRequestPackageInstalls()` (26) | `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` (26) | [REF]: apps targeting >25 must hold it to use `ACTION_INSTALL_PACKAGE`. |
| Alarms & reminders | SCHEDULE_EXACT_ALARM (signature\|privileged\|appop), 31 | `AlarmManager.canScheduleExactAlarms()` (31) | `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` (31) | See Q5 for 33/34 changes. |
| Full-screen intents | USE_FULL_SCREEN_INTENT (normal\|appop), 29 | `NotificationManager.canUseFullScreenIntent()` (34) | `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` (34) | [B14]. |
| Usage access | PACKAGE_USAGE_STATS (signature\|privileged\|development\|appop\|retailDemo), 23 | AppOpsManager `OPSTR_GET_USAGE_STATS` via `unsafeCheckOpNoThrow` (29, deprecated 36) / `checkOpNoThrow` | `Settings.ACTION_USAGE_ACCESS_SETTINGS` (21) | |
| Notification access (listener) | BIND_NOTIFICATION_LISTENER_SERVICE (signature; service-side) | `NotificationManager.isNotificationListenerAccessGranted(ComponentName)` (27) | `ACTION_NOTIFICATION_LISTENER_SETTINGS` (22) / `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` (30) | |
| Accessibility service | BIND_ACCESSIBILITY_SERVICE (signature; service-side) | `AccessibilityManager.getEnabledAccessibilityServiceList` (no dedicated check found) | `Settings.ACTION_ACCESSIBILITY_SETTINGS` (5) | |
| Do Not Disturb access | ACCESS_NOTIFICATION_POLICY (normal), 23 | `NotificationManager.isNotificationPolicyAccessGranted()` (23) | `Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS` (23) | [B15]: target 35 can no longer change global DND; calls create an implicit `AutomaticZenRule`. |
| Battery optimization exemption | REQUEST_IGNORE_BATTERY_OPTIMIZATIONS (normal), 23 | `PowerManager.isIgnoringBatteryOptimizations(pkg)` (23) | `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (23, direct dialog, needs the permission) / `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (23, list) | [REF]: the permission is "Required to use Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS". |
| Media management | MANAGE_MEDIA (signature\|appop\|preinstalled), 31 | `MediaStore.canManageMedia(ctx)` (31) | `Settings.ACTION_REQUEST_MANAGE_MEDIA` (31) | |
| Media routing control | MEDIA_ROUTING_CONTROL, 35 ("Only for use by role COMPANION_DEVICE_WATCH") | — | `Settings.ACTION_REQUEST_MEDIA_ROUTING_CONTROL` (35) | |
| Promoted (Live Update) notifications | POST_PROMOTED_NOTIFICATIONS (normal\|appops), 36.1 | `NotificationManager.canPostPromotedNotifications()` (36) | not found in SDK index | [NOTIF]. |
| App notification settings / channel | — | `areNotificationsEnabled()` (24), `getNotificationChannel(id).importance` (26) | `ACTION_APP_NOTIFICATION_SETTINGS` + `EXTRA_APP_PACKAGE` (26); `ACTION_CHANNEL_NOTIFICATION_SETTINGS` + `EXTRA_CHANNEL_ID` (26) | |
| App details (fallback for "permanently denied") | — | — | `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` (9), data `package:<pkg>` | |
| Manage contacts (new) | MANAGE_CONTACTS (signature\|preinstalled\|appop), 37.2 | not researched | not found | [REF]: "limited number of apps". |
| HID access (new) | ACCESS_HID (internal\|appop), 37.1 | not researched | not found | |
| Turn screen on | TURN_SCREEN_ON (signature\|privileged\|appop), 34 | not researched | not researched | |

Sources for the table: API levels — [SDK]; protection levels — [AOSP](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/AndroidManifest.xml) and [REF](https://developer.android.com/reference/android/Manifest.permission); behaviour notes — [B14](https://developer.android.com/about/versions/14/behavior-changes-14), [B15](https://developer.android.com/about/versions/15/behavior-changes-15), [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission).

### Inferences
- A library should expose special accesses as a separate type from runtime permissions (no `shouldShowRationale`, no "permanently denied"; result only observable on resume).
- `REQUEST_INSTALL_PACKAGES` protection differs between [REF] ("signature") and [AOSP] ("signature|appop"); the appop form is what the user toggles, so treat it as special access.
- Usage access and accessibility have no single boolean API; the library needs AppOpsManager / AccessibilityManager logic.

### Gaps
- No dedicated Settings action for ACCESS_LOCAL_NETWORK (`ACTION_MANAGE_APP_LOCAL_NETWORK` is not in the SDK); it is a normal runtime permission, so `ACTION_APPLICATION_DETAILS_SETTINGS` is the fallback.
- Settings actions/check APIs for MANAGE_CONTACTS (37.2), ACCESS_HID (37.1), TURN_SCREEN_ON (34) were not researched.
- OEM-specific "autostart" / background restriction screens (Xiaomi, Huawei, Samsung) were out of scope.

---

## Q3. Notification-specific behaviour

### Takeaway
On Android 13+, new installs have notifications off until POST_NOTIFICATIONS is granted; target ≤32 apps get a system-timed prompt at first channel creation, target ≥33 apps control the prompt; per-channel blocking still requires checking channels, and `areNotificationsEnabled()` is the authoritative app-level check on all versions.

### Cited Findings
- "If a user installs your app on a device that runs Android 13 or higher, your app's notifications are off by default." — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Target ≥33: "your app has complete control over when the permission dialog is displayed." Target ≤32: "the system shows the permission dialog the first time your app starts an activity after you create a notification channel, or when your app starts an activity and then creates its first notification channel." — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Target ≤32 + "Don't allow" once: "they aren't prompted again until they uninstall and reinstall your app, or you update your app to target Android 13 or higher." — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Swiping the dialog away leaves the permission state unchanged. — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Upgrade path: system pre-grants to eligible existing apps (must have an existing channel and not be disabled by the user on 12L or lower); a 12L-era disable persists; backup/restore onto a new 13+ device counts as "existing app". — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Deny blocks all channels "similar to the behavior that occurs when the user manually turns off all notifications for your app". Exemptions: media-session notifications; `CallStyle` notifications from self-managed calling apps (MANAGE_OWN_CALLS + ConnectionService + registerPhoneAccount). FGS notices still appear in Task Manager but not in the drawer when denied; no POST_NOTIFICATIONS needed to start an FGS. — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- Check with `areNotificationsEnabled()`; for Live Updates on 16+ also check promotion permission. — [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- API levels: `NotificationManager.areNotificationsEnabled()` 24, `getNotificationChannel()` 26, `ACTION_CHANNEL_NOTIFICATION_SETTINGS` / `EXTRA_CHANNEL_ID` 26, `canUseFullScreenIntent()` 34, `canPostPromotedNotifications()` 36 — [SDK]
- POST_NOTIFICATIONS added API 33, dangerous|instant — [SDK]; [AOSP](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/AndroidManifest.xml)

### Inferences
- Library state for notifications on API 24–32: derive from `NotificationManagerCompat.areNotificationsEnabled()` (cannot be "requested"; only deep-link to settings). On 33+: runtime permission + same check (user can still disable from Settings after granting).
- Per-channel state (importance `IMPORTANCE_NONE`) should be a separate query, since app-level "enabled" can coexist with a blocked channel.
- With minSdk 24 and compileSdk 37 the library's consumer apps will target ≥33, so the "prompt at channel creation" path matters only for legacy consumers.

### Gaps
- Whether `POST_PROMOTED_NOTIFICATIONS` has a dedicated Settings action could not be confirmed.

---

## Q4. Auto-reset / hibernation, one-time permissions, repeated denial, groups, self-revocation

### Takeaway
Since API 30 location/mic/camera can be granted "Only this time", two denials equal "don't ask again", unused apps lose runtime permissions automatically, and permission groups are a UI convenience that apps must not rely on.

### Cited Findings
- One-time permissions: from API 30, location, microphone or camera dialogs include "Only this time"; access lasts while the activity is visible, briefly after backgrounding, or until an FGS started while visible stops; revocation kills the app process. — [REQ](https://developer.android.com/training/permissions/requesting)
- Repeated denial: "if the user taps Deny for a specific permission more than once during your app's lifetime of installation on a device, the user will no longer see the system permissions dialog ... considered a permanent denial." `dumpsys package` shows `USER_SET` after one denial and `USER_FIXED` after permanent denial; reset with `adb shell pm clear-permission-flags PKG PERM user-set user-fixed`. — [REQ](https://developer.android.com/training/permissions/requesting)
- "A permission might be denied automatically, without the user taking any action. (A permission might be granted automatically as well.)" — [REQ](https://developer.android.com/training/permissions/requesting)
- Groups: "don't assume that permissions appear in the same permission group"; dialog text references the group but "your app must not rely on permissions being within or outside of a specific permission group." — [REQ](https://developer.android.com/training/permissions/requesting)
- Counter-example of group auto-grant still in use: ACCESS_LOCAL_NETWORK users "who have already granted other NEARBY_DEVICES permissions aren't prompted again"; the platform also resets the denial counter for ACCESS_LOCAL_NETWORK so apps can ask again after a NEARBY_DEVICES denial. — [B17](https://developer.android.com/about/versions/17/behavior-changes-17); [LNP](https://developer.android.com/privacy-and-security/local-network-permission)
- Auto-reset: apps targeting 30+ unused "for a few months" have sensitive runtime permissions reset (see app hibernation). — [REQ](https://developer.android.com/training/permissions/requesting)
- API markers: `PackageManager.isAutoRevokeWhitelisted()` (30), `Intent.ACTION_AUTO_REVOKE_PERMISSIONS` (30) — [SDK]
- Self-revocation: `Context.revokeSelfPermissionOnKill()` / `revokeSelfPermissionsOnKill()` on API 33+, asynchronous, kills all processes of the UID; revoke all permissions in a group for Settings to show no access. — [REQ](https://developer.android.com/training/permissions/requesting); [SDK]
- Background-location reminder notification after first background access on 29+. — [LOC](https://developer.android.com/develop/sensors-and-location/location/permissions)
- `SCHEDULE_EXACT_ALARM` revocation stops the app and cancels all future exact alarms; grant sends `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`. — [ALARM](https://developer.android.com/develop/background-work/services/alarms)

### Inferences
- `shouldShowRequestPermissionRationale()` is false both before the first ask and after permanent denial; a library must persist "has asked before" to tell "not yet asked" from "permanently denied".
- One-time grants and auto-reset mean the library must re-check state on every use and on every resume, never cache a GRANTED result.

### Gaps
- The hibernation backport to API 23–29 via Google Play services (`PackageManagerCompat.getUnusedAppRestrictionsStatus`, `IntentCompat.createManageUnusedAppRestrictionsIntent`) was not fetched this session (the [app hibernation page](https://developer.android.com/topic/performance/app-hibernation) is the source to verify).
- Exact auto-reset period ("a few months") is not quantified in the fetched page.

---

## Q5. Target-SDK-dependent behaviours (what changes when targetSdk is raised)

### Takeaway
Most permission behaviour is keyed to targetSdk: raising it to 29/30/31/33/34/35/36/37 each adds new obligations (background location, Bluetooth, notifications, media, exact alarms, FGS types, health, local network).

### Cited Findings
| Target | Change | Source |
|---|---|---|
| 29 | Must declare ACCESS_BACKGROUND_LOCATION for background access; FGS type `location` required for location in FGS | [LOC](https://developer.android.com/develop/sensors-and-location/location/permissions), [REQ](https://developer.android.com/training/permissions/requesting) |
| 30 | No "Allow all the time" in dialog; background location granted on Settings page (incremental request). Auto-reset of unused apps' permissions. WRITE_EXTERNAL_STORAGE has no effect. | [LOCBG](https://developer.android.com/develop/sensors-and-location/location/permissions/background), [REQ](https://developer.android.com/training/permissions/requesting), [REF](https://developer.android.com/reference/android/Manifest.permission) |
| 31 | BLUETOOTH_SCAN/CONNECT/ADVERTISE runtime ("Nearby devices"); legacy BT permissions `maxSdkVersion=30`. Exact alarms need "Alarms & reminders" (SCHEDULE_EXACT_ALARM) or SecurityException. Approximate-location choice (user may grant approximate even if FINE requested). | [BT](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions), [ALARM](https://developer.android.com/develop/background-work/services/alarms), [LOC](https://developer.android.com/develop/sensors-and-location/location/permissions) |
| 33 | App controls POST_NOTIFICATIONS prompt; READ_MEDIA_* replace READ_EXTERNAL_STORAGE ("no effect" from 33); USE_EXACT_ALARM available; SCHEDULE_EXACT_ALARM not pre-granted to fresh installs targeting 33+. | [NOTIF](https://developer.android.com/develop/ui/views/notifications/notification-permission), [REF](https://developer.android.com/reference/android/Manifest.permission), [ALARM](https://developer.android.com/develop/background-work/services/alarms) |
| 34 | FGS type required for every FGS (with matching `FOREGROUND_SERVICE_*` permission); partial photo access (READ_MEDIA_VISUAL_USER_SELECTED) else compatibility mode; USE_FULL_SCREEN_INTENT limited to calling/alarm apps (Play revokes others; still enabled for apps installed before the OS update; user-toggleable); BLUETOOTH_CONNECT enforced on `getProfileConnectionState`; MediaProjection consent per session. On Android 14, SCHEDULE_EXACT_ALARM is denied after backup/restore but pre-granted to existing holders on OS upgrade. | [B14](https://developer.android.com/about/versions/14/behavior-changes-14), [ALARM](https://developer.android.com/develop/background-work/services/alarms) |
| 35 | `dataSync`/`mediaProcessing` FGS 6 h per 24 h timeout; BOOT_COMPLETED receivers cannot start dataSync/camera/mediaPlayback/phoneCall/mediaProjection/microphone FGS; SYSTEM_ALERT_WINDOW FGS exemption needs a visible overlay; cannot change global DND. | [B15](https://developer.android.com/about/versions/15/behavior-changes-15) |
| 36 | BODY_SENSORS(_BACKGROUND) → `android.permission.health.*` (READ_HEART_RATE, READ_HEALTH_DATA_IN_BACKGROUND, ...) incl. FGS type health; privacy-policy activity required on mobile; app-owned photos pre-selected in partial picker. | [B16](https://developer.android.com/about/versions/16/behavior-changes-16) |
| 37 | ACCESS_LOCAL_NETWORK enforced (LAN blocked by default); standard OTP SMS delayed 3 h for most apps; CP2 PII column restriction and strict SQL without READ_CONTACTS; background audio needs WIU FGS (or exact-alarm permission + USAGE_ALARM); Play requires location button for session-only location. | [B17](https://developer.android.com/about/versions/17/behavior-changes-17), [LNP](https://developer.android.com/privacy-and-security/local-network-permission), [LOC](https://developer.android.com/develop/sensors-and-location/location/permissions) |

**Local network permission details (Android 17)** — [LNP](https://developer.android.com/privacy-and-security/local-network-permission):
- Covers outbound/inbound TCP and UDP unicast/multicast/broadcast to local addresses (RFC1918, link-local, CGNAT 100.64/10, multicast, 255.255.255.255) on Wi-Fi/Ethernet, not cellular or VPN; `.local` mDNS resolution needs it; WebView traffic inherits the host app's state.
- Exceptions: DNS server on LAN at port 53; Output Switcher casting; `NsdManager` system picker (`DiscoveryRequest.FLAG_SHOW_PICKER`) — connections to picker-returned addresses need no permission.
- Split permission: target < 37 with INTERNET gets an implicit grant; "Don't request ACCESS_LOCAL_NETWORK at runtime prior to targeting SDK 37." Target ≥ 37: blocked by default; declare and request.
- Errors: UDP `EPERM`; TCP typically timeout; NDK `android_getnetworkblockedreason()` returns `ANDROID_NETWORK_BLOCKED_REASON_LNP`.
- Android 16 opt-in (`RESTRICT_LOCAL_NETWORK` compat flag + NEARBY_WIFI_DEVICES) is deprecated.

**Exact alarm details** — [ALARM](https://developer.android.com/develop/background-work/services/alarms); [REF](https://developer.android.com/reference/android/Manifest.permission):
- USE_EXACT_ALARM: granted automatically, cannot be revoked by user, Play policy restricted, target ≥33 only; declare `SCHEDULE_EXACT_ALARM android:maxSdkVersion="32"` if switching to USE_EXACT_ALARM on 33+.
- SCHEDULE_EXACT_ALARM: "Apps need to target API S or above to be able to request this permission. ... apps targeting lower API levels do not need this permission"; holders targeting ≤33 stay in WORKING_SET or lower standby bucket.
- Exact alarms set with `OnAlarmListener` (e.g., `setExact(..., OnAlarmListener, ...)`) do not require SCHEDULE_EXACT_ALARM.

### Inferences
- The library's per-permission metadata should carry `minApi` (constant exists), `runtimeFromApi`, `targetSdkGate` (behaviour only when consumer target ≥ N), and recommended `maxSdkVersion` for manifest merging (READ_EXTERNAL_STORAGE ≤32, WRITE_EXTERNAL_STORAGE ≤29, BLUETOOTH/BLUETOOTH_ADMIN ≤30, ACCESS_FINE_LOCATION ≤30 when neverForLocation, SCHEDULE_EXACT_ALARM ≤32 when using USE_EXACT_ALARM).
- Since the library compiles against 37 but consumers choose targetSdk, it should read `applicationInfo.targetSdkVersion` at runtime to decide e.g. whether to request ACCESS_LOCAL_NETWORK (only when target ≥37) or health permissions vs BODY_SENSORS (target ≥36).

### Gaps
- The full FGS type → required runtime permission mapping (e.g., `camera` needs CAMERA, `microphone` needs RECORD_AUDIO, `connectedDevice` needs one of BLUETOOTH_* / CHANGE_NETWORK_STATE / UWB_RANGING etc.) was not fetched; source to verify: [FGS types page](https://developer.android.com/develop/background-work/services/fgs/service-types).
- The Android 12 approximate-location dialog detail (FINE must be requested together with COARSE, else the request is ignored on target 31+) and the "upgrade to precise" flow were not captured verbatim from the runtime-location page this session.
- Android 14 "all apps" page (e.g., READ_MEDIA_VISUAL_USER_SELECTED compatibility mode details) was not fetched.
