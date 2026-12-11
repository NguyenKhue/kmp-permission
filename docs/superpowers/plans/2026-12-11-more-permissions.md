# Thêm các quyền còn lại — kế hoạch

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 14 module quyền mới và `LocationAlwaysPermission`, cùng bảy `PermissionStatus`, chạy trên Android và iOS.

**Architecture:** Mỗi module chép khuôn `permission-camera`: `commonMain` có `public object XxxPermission : Permission` +
`internal expect fun xxxHandler()`, `androidMain` có `AndroidPermissionHandler`, `iosMain` có `IosPermissionHandler` và
hàm ánh xạ thuần `xxxStatusOf(raw)`. Core Android thêm ba móc (context trong `requestedPermissions`,
`requiredPermissions` + `declaredPermissions`, `prerequisite`); core iOS không đổi.

**Tech Stack:** Kotlin 2.5.0 KMP, AGP 9.5.3 (`androidMultiplatformLibrary`), Robolectric `@Config(sdk = [35])`,
Kotlin/Native iOS SDK 27.2, kotlinx-coroutines-test.

**Spec:** `docs/superpowers/specs/2026-12-11-more-permissions-design.md`

**Cách chạy:** opencode viết code (không build, không commit); phiên chính review diff, build + test một lần ở Task 7,
rồi commit theo nhóm. Các task opencode chạy **tuần tự** vì cùng sửa `settings.gradle.kts`.

## Global Constraints

- `explicitApi()`; mọi thứ public là API phát hành. Handler và hàm ánh xạ là `internal`/`private`.
- Mỗi module opt-in `dev.lowtide.permission.PermissionModuleApi` trong `sourceSets.all { languageSettings.optIn(...) }`.
- Core không import framework quyền iOS nào; module không tự khai `<uses-permission>`.
- iOS: ánh xạ theo **tên** hằng số; giá trị lạ → `PermissionStatus.PermanentlyDenied` + `NSLog("kmp-permission: unknown …")`.
  Enum Kotlin (Speech) đọc trong `runCatching`, lỗi → `PermanentlyDenied` + log.
- iOS completion: `suspendCancellableCoroutine`, `if (continuation.isActive) continuation.resume(Unit)`.
- Kiểu hằng số (đã dump từ klib): `PHAuthorizationStatus*`, `CNAuthorizationStatus*`, `EKAuthorizationStatus*`,
  `CBManagerAuthorization*`, `CMAuthorizationStatus*`, `MPMediaLibraryAuthorizationStatus*` là `Long`;
  `ATTrackingManagerAuthorizationStatus*` là `ULong`; `SFSpeechRecognizerAuthorizationStatus`, `CNEntityType`,
  `EKEntityType` là Kotlin enum. `EKAuthorizationStatusAuthorized` và `…FullAccess` cùng giá trị 3: chỉ dùng `FullAccess`.
- Test Android: Robolectric `@Config(sdk = [35])` (thêm `sdk = [x]` khi test nhánh API cũ), tên test `snake_case`.
- Prompt opencode luôn có: "Do NOT run gradle, xcodebuild, fastlane or any build/test command. Only edit code and report
  what you changed." và "Do not commit."

## Review Focus

1. Ứng dụng khai báo thiếu quyền tuỳ chọn (chỉ IMAGES, chỉ READ_CONTACTS, chỉ CONNECT) → không ném, `Granted` khi phần đã
   khai được cấp. Test ở Task 1 (controller) và Task 3/4 (handler).
2. `LocationAlwaysPermission` gọi khi foreground đang `PermanentlyDenied` → trả `PermanentlyDenied`, không mở dialog
   background. Test ở Task 1 (`prerequisite_blocks_status`).
3. Bluetooth iOS: callback `didUpdateState` và poll cùng thấy trạng thái đổi → resume đúng một lần. Test ở Task 4.
4. Quyền chỉ-một-nền-tảng gọi `request()` → trả ngay, không ném, không treo (iOS `Unavailable` không có key; Android
   `Granted` không có quyền manifest). Test ở Task 4 và 5.
5. iOS Always bước 2 gọi lần hai trong cùng process → trả ngay. Test ở Task 2.

---

### Task 1: Core Android — context, quyền tuỳ chọn, prerequisite

**Files:**
- Modify: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/AndroidPermissionHandler.kt`
- Modify: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/AndroidPermissionController.kt`
- Create: `permission-core/src/androidMain/kotlin/dev/lowtide/permission/DeclaredPermissions.kt`
- Modify: handler Android của camera, microphone, notifications, location và test của chúng (đổi chữ ký)
- Test: `permission-core/src/androidHostTest/kotlin/dev/lowtide/permission/AndroidPermissionControllerTest.kt`

**Interfaces:**
- Produces:
  - `AndroidPermissionHandler.requestedPermissions(context: Context, sdkInt: Int): List<String>`
  - `AndroidPermissionHandler.requiredPermissions(context: Context, sdkInt: Int): List<String> = requestedPermissions(context, sdkInt)`
  - `AndroidPermissionHandler.prerequisite: Permission? get() = null`
  - `@PermissionModuleApi public fun declaredPermissions(context: Context): Set<String>` (top-level, cache theo process,
    đọc `GET_PERMISSIONS` của chính app)

- [ ] **Step 1: Viết test controller**
  - `optional_undeclared_permission_is_not_requested`: handler requested `[CAMERA, RECORD_AUDIO]`, required `[CAMERA]`,
    manifest test chỉ khai CAMERA → `request()` không ném, dialog chỉ nhận `[CAMERA]`.
  - `required_undeclared_permission_throws`: required chứa quyền không khai → `IllegalStateException` nêu tên quyền.
  - `prerequisite_blocks_status`: handler có `prerequisite` = handler phụ ở `PermanentlyDenied` → `status()` trả
    `PermanentlyDenied`.
  - `prerequisite_is_requested_first`: prerequisite `NotDetermined` → `request()` mở dialog với quyền của prerequisite,
    không phải quyền gốc; kết quả là `status()` của quyền gốc.
  - `granted_prerequisite_requests_own_permissions`: prerequisite `Granted` → dialog nhận quyền gốc.
  Dùng `TestHandler` có sẵn, thêm handler phụ thứ hai cho prerequisite.
- [ ] **Step 2: Đổi chữ ký trong core và bốn module v1**; v1 giữ `requiredPermissions` mặc định.
- [ ] **Step 3: Controller** — `status()` theo thứ tự: `isAvailable`/`isRestricted` của quyền gốc; rồi nếu `prerequisite`
  khác null và `status(prerequisite)` không phải `Granted`/`Limited` thì trả nó; rồi các bước cũ. `request()`: kiểm `requiredPermissions` đã khai; nếu prerequisite chưa đạt thì
  `request(prerequisite)` rồi trả `status(permission)`; danh sách dialog và rationale là `requestedPermissions ∩ declared`.
- [ ] **Step 4: Test bốn module v1** đổi `requestedPermissions(35)` thành `requestedPermissions(application, 35)`.

### Task 2: Location Always

**Files:**
- Modify: `permission-location/src/commonMain/kotlin/dev/lowtide/permission/location/LocationPermission.kt` (thêm object)
- Modify: `permission-location/src/androidMain/.../LocationPermissionHandler.android.kt`
- Modify: `permission-location/src/iosMain/.../LocationPermissionHandler.ios.kt`
- Test: `permission-location/src/androidHostTest/.../LocationAlwaysPermissionHandlerTest.kt`,
  `permission-location/src/iosTest/.../LocationAlwaysPermissionHandlerIosTest.kt`

**Interfaces:**
- Consumes: `prerequisite`, `requestedPermissions(context, sdkInt)` (Task 1); `PromptWaiter` có sẵn.
- Produces: `public object LocationAlwaysPermission : Permission`; `internal expect fun locationAlwaysHandler()`;
  iOS `internal fun locationAlwaysStatusOf(raw: CLAuthorizationStatus): PermissionStatus`.

- [ ] **Step 0 (phiên chính, trước khi giao):** trên simulator iPhone 17 / iOS 27.2, xin When-In-Use rồi
  `requestAlwaysAuthorization`, log `WillResignActive`/`DidBecomeActive` và delegate khi chọn "Keep Only While Using"
  và "Change to Always Allow". Ghi kết quả vào spec. Có resign → nhánh 1 (PromptWaiter + 1 s nếu không resign); không →
  nhánh 2 (chờ delegate tối đa 10 s).
- [ ] **Step 1: Test Android** — `requests_background_on_29_plus` (`[ACCESS_BACKGROUND_LOCATION]`),
  `requests_foreground_below_29` (`@Config(sdk = [28])`), `background_granted_is_granted`,
  `foreground_only_is_limited_foreground` (`Limited(ForegroundLocationOnly)`), `prerequisite_is_location_permission`,
  `flag_key_is_location_always`.
- [ ] **Step 2: Test iOS** — `locationAlwaysStatusOf`: notDetermined → NotDetermined, whenInUse →
  `Limited(ForegroundLocationOnly)`, always → Granted, denied → PermanentlyDenied, restricted → Restricted, 99 →
  PermanentlyDenied; `can_prompt_foreground_only_once_per_process` (true trước khi gọi bước 2, false sau);
  (Step 0 đã đo: nhánh 1.) Waiter bước 2: `no_resign_within_2s_finishes` (không sự kiện nào → xong ở 2 s ảo),
  `resign_then_active_finishes`, `resign_cancels_the_2s_limit` (resign ở 1 s, không active → vẫn chờ ở 10 s ảo),
  `delegate_change_finishes`. Có thể mở rộng `PromptWaiter` bằng tham số `noPromptLimit: Duration?` (null cho bước 1).
- [ ] **Step 3: Implement.** iOS keys `NSLocationWhenInUseUsageDescription`, `NSLocationAlwaysAndWhenInUseUsageDescription`.
  Một `CLLocationManager` + delegate dùng chung cho hai handler trong module (delegate báo cho cả hai waiter).
  `prompt()`: `NotDetermined` → `requestWhenInUseAuthorization` (y như `LocationIosHandler`);
  `Limited(ForegroundLocationOnly)` → đặt cờ process rồi `requestAlwaysAuthorization` và chờ theo nhánh đã đo.

### Task 3: Photos, Contacts, Calendar, Reminders (opencode lượt 1)

**Files:** mỗi module `permission-<tên>/build.gradle.kts` (chép camera, đổi namespace `dev.lowtide.permission.<tên>`),
`src/commonMain/.../<Tên>Permission.kt`, `src/androidMain/.../<Tên>PermissionHandler.android.kt`,
`src/iosMain/.../<Tên>PermissionHandler.ios.kt`, `src/androidHostTest/...Test.kt`, `src/iosTest/...IosTest.kt`;
`settings.gradle.kts` thêm `include`. Package: `dev.lowtide.permission.photos|contacts|calendar|reminders`.

**Interfaces:**
- Consumes: Task 1 (`requiredPermissions`, `declaredPermissions`).
- Produces: `PhotosPermission`, `ContactsPermission`, `CalendarPermission`, `RemindersPermission`;
  `photosStatusOf(Long)`, `contactsStatusOf(Long)`, `calendarStatusOf(Long)`, `remindersStatusOf(Long)`.

- [ ] **Step 1: Test ánh xạ iOS**, mỗi case + 99:
  - photos: NotDetermined/Restricted/Denied→PermanentlyDenied/Authorized→Granted/Limited→`Limited(SelectedPhotos)`;
  - contacts: như trên, Limited→`Limited(SelectedContacts)`;
  - calendar: FullAccess→Granted, WriteOnly→`Limited(WriteOnlyCalendar)`; `can_prompt_write_only` true;
  - reminders: FullAccess→Granted, WriteOnly→PermanentlyDenied.
- [ ] **Step 2: Test Android**:
  - photos: `requests_media_on_34` = `[READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED]`;
    `requests_storage_on_32` (`sdk = [32]`) = `[READ_EXTERNAL_STORAGE]`; `user_selected_only_is_limited`;
    `images_only_declared_and_granted_is_granted`;
  - contacts: `required_is_read_only`; `read_granted_is_granted`;
  - calendar: `write_only_is_limited`; `read_granted_is_granted`;
  - reminders: `android_is_unavailable` (`isAvailable` false).
- [ ] **Step 3: Implement** theo bảng spec. iOS: Photos `PHPhotoLibrary.authorizationStatusForAccessLevel(PHAccessLevelReadWrite)`
  / `requestAuthorizationForAccessLevel`; Contacts `CNContactStore.authorizationStatusForEntityType(CNEntityType.CNEntityTypeContacts)`
  / `CNContactStore().requestAccessForEntityType`; Calendar/Reminders `EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeEvent|Reminder)`
  / `requestFullAccessToEventsWithCompletion` / `requestFullAccessToRemindersWithCompletion` (giữ `EKEventStore` trong
  field). Keys theo spec. Calendar `canPrompt` = NotDetermined hoặc `Limited(WriteOnlyCalendar)`.

### Task 4: Bluetooth, Motion, Media library, Speech, Tracking (opencode lượt 2)

**Files:** như Task 3, package `bluetooth|motion|medialibrary|speech|tracking`, module `permission-media-library`.

**Interfaces:**
- Produces: `BluetoothPermission`, `MotionPermission`, `MediaLibraryPermission`, `SpeechPermission`,
  `TrackingPermission`; `bluetoothStatusOf(Long)`, `motionStatusOf(Long)`, `mediaLibraryStatusOf(Long)`,
  `speechStatusOf(SFSpeechRecognizerAuthorizationStatus)`, `trackingStatusOf(ULong)`;
  `internal class AuthorizationPoller(interval: Duration = 500.milliseconds, isDetermined: () -> Boolean)` với
  `suspend fun await(start: () -> Unit)` — viết một bản trong mỗi module dùng (bluetooth, motion); không đưa vào core.

- [ ] **Step 1: Test iOS** — ánh xạ mỗi case + giá trị lạ cho năm hàm; `poller_finishes_when_determined`,
  `callback_and_poll_resume_once`, `cancel_releases_the_waiter` (dispatcher test); `tracking_skips_prompt_when_inactive`
  nếu tách được kiểm `applicationState` qua tham số inject.
- [ ] **Step 2: Test Android** — bluetooth `requests_scan_connect_on_31`, `requests_fine_location_on_30` (`sdk = [30]`),
  `connect_only_declared_is_enough`, `no_bluetooth_feature_is_unavailable`; motion `requests_activity_recognition_on_29`,
  `below_29_is_granted` (`sdk = [28]`); media library `requests_audio_on_33`, `requests_storage_on_32`; speech và tracking
  `android_is_granted` (`requestedPermissions` rỗng, `grantedStatus` = Granted).
- [ ] **Step 3: Implement.** Bluetooth: status `CBManager.authorization`; prompt tạo `CBCentralManager(delegate, null)` giữ
  trong field tới khi poller xong, delegate `CBCentralManagerDelegateProtocol.centralManagerDidUpdateState` báo poller.
  Motion: `CMMotionActivityManager.isActivityAvailable()` false → `Unavailable`; prompt
  `queryActivityStartingFromDate(NSDate(), NSDate(), NSOperationQueue.mainQueue) { _, _ -> }` + poller trên
  `CMMotionActivityManager.authorizationStatus()`. Media `MPMediaLibrary.requestAuthorization`; Speech
  `SFSpeechRecognizer.requestAuthorization`; Tracking `ATTrackingManager.requestTrackingAuthorizationWithCompletionHandler`,
  chỉ khi `UIApplicationStateActive`. Keys theo spec.

### Task 5: Nhóm C (opencode lượt 3)

**Files:** module `permission-phone`, `permission-sms`, `permission-call-log`, `permission-body-sensors`,
`permission-nearby-wifi`; package `phone|sms|calllog|bodysensors|nearbywifi`. iOS handler mỗi object:
`usageDescriptionKeys = emptyList()`, `status() = Unavailable`, `prompt()` không làm gì.

**Interfaces:**
- Produces: `PhoneStatePermission`, `PhoneNumbersPermission`, `CallPhonePermission`, `AnswerPhoneCallsPermission`,
  `SendSmsPermission`, `ReadSmsPermission`, `ReceiveSmsPermission`, `CallLogPermission`, `BodySensorsPermission`,
  `NearbyWifiPermission`. Cờ: `phone_state`, `phone_numbers`, `call_phone`, `answer_phone_calls`, `send_sms`,
  `read_sms`, `receive_sms`, `call_log`, `body_sensors`, `nearby_wifi`.

- [ ] **Step 1: Test Android** — mỗi object: quyền được xin ở API 35; `phone_numbers_below_26_is_unavailable`
  (`sdk = [25]`), `answer_calls_below_26_is_unavailable`; `no_telephony_is_unavailable` cho call phone, answer, ba SMS;
  `body_sensors_uses_heart_rate_on_36_target_36` (`sdk = [36]`, `targetSdkVersion = 36`) và `body_sensors_uses_body_sensors_on_35`;
  `nearby_wifi_uses_fine_location_on_32`; `no_wifi_is_unavailable`.
- [ ] **Step 2: Test iOS** — một test mỗi module: status `Unavailable`, `usageDescriptionKeys` rỗng.
- [ ] **Step 3: Implement.** Kiểm `FEATURE_TELEPHONY` (gọi, nhận cuộc gọi, SMS), `FEATURE_WIFI`. Body sensors chọn quyền theo
  `Build.VERSION.SDK_INT >= 36 && context.applicationInfo.targetSdkVersion >= 36` → `"android.permission.health.READ_HEART_RATE"`.
  KDoc SMS/call log nói rõ `hardRestricted` và chính sách Play.

### Task 6: Sample và README (opencode lượt 4)

**Files:** `sample/shared/build.gradle.kts`, `SampleApp.kt` (danh sách + `label()` cho mọi object; màn hình cuộn được),
`sample/androidApp/src/main/AndroidManifest.xml` (mọi `<uses-permission>`, `READ_EXTERNAL_STORAGE maxSdkVersion="32"`),
`sample/iosApp/iosApp/Info.plist` (mọi key iOS), `README.md` (bảng module, khai báo Android, key iOS, hành vi quyền
chỉ-một-nền-tảng).

- [ ] **Step 1:** Sửa các file trên. Không thêm dependency mới.

### Task 7: Build, test, chạy thật, commit (phiên chính)

- [ ] **Step 1:** Review diff từng lượt opencode, sửa lỗi interop.
- [ ] **Step 2:** `./gradlew build` và `./gradlew iosSimulatorArm64Test` → BUILD SUCCESSFUL, mọi test pass.
- [ ] **Step 3:** Simulator iOS 27.2: photos, contacts, calendar, reminders, media library, speech, tracking, bluetooth,
  location always; motion phải ra `Unavailable`. Emulator `emulator-5554`: photos (chọn một số ảnh → Limited), contacts,
  calendar, bluetooth, motion, location always, phone, SMS (ghi lại SMS/call log hardRestricted đọc ra gì).
- [ ] **Step 4:** Commit theo nhóm (core + location always; A/B; C; sample + README).
