# Android PermissionController và module theo quyền

Ngày: 2026-12-10. Nền: `docs/research/reports/Khảo sát quyền Android iOS KMP.md` (mục "Máy trạng thái", "Check, request và
đường đi của kết quả", bảng quyết định còn mở), thiết kế trạng thái `2026-12-10-permission-status-design.md`, thiết kế
launcher `2026-12-10-android-activity-launcher-design.md` (đã làm: `ActivityTracker`, `PermissionRequester`,
`PermissionsAndroid.install`).

## Mục đích

Có `PermissionController` thật trên Android: `status()` và `request()` trả một trong bảy `PermissionStatus`, suy được
`PermanentlyDenied` mà API công khai không cho đọc thẳng. Đồng thời thay `enum class Permission` (placeholder) bằng định
danh mở, để thêm quyền không phá API và để mỗi app iOS chỉ link framework của quyền nó dùng.

- Mục tiêu: bốn quyền v1 (camera, microphone, notifications, location foreground) chạy thật trên Android; thêm quyền sau
  này là thêm module, không đổi core; lỗi "dùng quyền không có module" lộ ra lúc compile.
- Không làm: iOS controller (vòng thiết kế sau; module chỉ có chỗ cắm iOS rỗng), background location, special access,
  batch nhiều quyền, Compose UI, `statusFlow`/refresh theo resume.
- Phản mục tiêu: báo `PermanentlyDenied` cho người dùng mới chỉ dismiss hộp thoại; app chỉ dùng camera mà bị Apple bắt khai
  key Location (ITMS-90683); dựa vào tính năng Kotlin còn Beta trong API công khai.

## Các hướng đã cân nhắc (người dùng đã chọn)

**Định danh quyền.** (a) giữ `enum class Permission` trong core, controller Android có một `when` đầy đủ: đơn giản, nhưng
mỗi lần thêm quyền là breaking change với `when` của người dùng. **(b) `Permission` là interface, mỗi quyền là một object
mang handler theo nền tảng** — chọn: thêm quyền không phá ai, và iOS vốn buộc mỗi framework một module.

**Chia module.** **Mỗi quyền một module** chứa cả Android lẫn iOS — chọn. Gộp một module thì Android không thiệt (R8 xoá
code thừa, thư viện không tự khai `<uses-permission>`), nhưng binary iOS của mọi app tham chiếu mọi framework quyền và
dễ dính ITMS-90683 (moko 0.19.0, Grant 3.0.0 đã phải tách sau khi bị báo). Phương án "Android trong core, chỉ iOS tách"
bị loại vì object quyền không còn chung được trong `commonMain`. Tốn thêm khoảng 20 artifact nhỏ khi publish, một tag
vẫn phát hành tất cả; module gom `permission-all` có thể thêm sau, không thuộc thiết kế này.

**Không dùng `expect object`.** `expect`/`actual` cho class/object còn Beta (phải bật cờ, có cảnh báo). Object quyền là
`object` thường trong `commonMain`, handler lấy qua `internal expect fun` (ổn định).

**Lần request đầu mơ hồ.** Lần đầu, "không cấp + rationale vẫn `false`" có thể là dismiss (phổ biến) hoặc bị chính sách
khoá (hiếm), không phân biệt được. Chọn báo **`NotDetermined`**: đúng với dismiss; với quyền bị khoá thì
`PermanentlyDenied` cũng không giúp (Settings ghi "do quản trị viên kiểm soát"). Phần khoá đọc được thì báo `Restricted`
(xem dưới).

## Thiết kế

### Định danh (permission-core, commonMain)

```kotlin
public interface Permission {
    @PermissionModuleApi public val handler: PermissionHandler
}
public interface PermissionHandler          // marker; mỗi nền tảng có interface con
@RequiresOptIn(level = ERROR) public annotation class PermissionModuleApi
```

`enum class Permission` cũ bị xoá. `PermissionController` giữ nguyên chữ ký (`status`, `request`, `openAppSettings`).
`@PermissionModuleApi` che `handler` và các interface handler khỏi code app; chỉ module quyền opt-in.

### Móc Android (permission-core, androidMain, `@PermissionModuleApi`)

```kotlin
public interface AndroidPermissionHandler : PermissionHandler {
    public val flagKey: String                                   // khoá cờ "đã hỏi", ổn định qua các phiên bản
    public fun requestedPermissions(sdkInt: Int): List<String>   // [] = API này không có hộp thoại runtime
    public fun isAvailable(context: Context): Boolean = true     // phần cứng có không
    public fun isRestricted(context: Context): Boolean = false   // tín hiệu chính sách công khai
    public fun grantedStatus(context: Context): PermissionStatus? // Granted/Limited khi có quyền truy cập, null khi không
}
```

### Suy trạng thái (AndroidPermissionController, internal, core androidMain)

`status(p)` — chỉ cần `applicationContext`, riêng rationale mượn Activity started hiện tại của `ActivityTracker` (không có
Activity thì coi rationale là `false`):

1. `!isAvailable` → `Unavailable`.
2. `isRestricted` → `Restricted`.
3. `grantedStatus` khác null → giá trị đó.
4. `requestedPermissions(SDK_INT)` rỗng → `PermanentlyDenied` (chỉ Settings đổi được; ví dụ notifications dưới API 33).
5. Rationale `true` với bất kỳ quyền nào trong danh sách → `Denied`.
6. Cờ "đã hỏi" bật → `PermanentlyDenied`.
7. Còn lại → `NotDetermined`.

`request(p)`:

- Kiểm mọi quyền trong `requestedPermissions` có trong manifest của app (`PackageManager.getPackageInfo(…, GET_PERMISSIONS).requestedPermissions`);
  thiếu → `IllegalStateException` nêu tên quyền (lỗi lập trình, theo spec trạng thái).
- `status` hiện tại là `Granted`, `Unavailable`, `Restricted`, hoặc danh sách rỗng → trả luôn, không launch.
- Mọi trạng thái khác, **kể cả `PermanentlyDenied`**, đều launch qua `PermissionRequester`: hệ thống trả ngay không UI nếu
  thật sự bị chặn, còn nếu cờ đã lỗi thời (người dùng đặt lại "Hỏi mỗi lần" trong Settings) thì hộp thoại hiện và trạng
  thái tự sửa.
- Kết quả khác `null` và (có quyền nào được cấp **hoặc** rationale sau request là `true`) → bật cờ. Kết quả `null`
  (không có Activity, Activity đóng, kết quả rỗng, bị huỷ) và lần đầu mơ hồ → không ghi cờ.
- Trả `status(p)` đọc lại, không tự dựng từ map kết quả.

Hệ quả kiểm được: Android 11+ "từ chối hai lần" và Android 6–10 "Don't ask again" đều rơi đúng nhánh mà không cần nhánh
riêng theo version (không tick thì rationale vẫn `true` → `Denied`).

**Cờ "đã hỏi".** `SharedPreferences` riêng tên `dev.lowtide.permission`, key `flagKey`, luôn bật, không DataStore
(một boolean đọc đồng bộ). Xoá dữ liệu app/cài lại thì cờ và flag hệ thống cùng mất nên vẫn nhất quán.

**`openAppSettings()`.** `ACTION_APPLICATION_DETAILS_SETTINGS` với `package:<pkg>` từ application context
(`FLAG_ACTIVITY_NEW_TASK`); không có Activity xử lý thì `ACTION_SETTINGS`.

**Cài đặt.** `PermissionsAndroid.install(application): PermissionController` — đổi kiểu trả từ `Unit`; gọi lại trả cùng
instance. Thêm `PermissionsAndroid.controller` (ném `IllegalStateException` khi chưa install) cho code không giữ giá trị trả.

### Bốn module quyền

Mỗi module: KMP (android + `iosArm64` + `iosSimulatorArm64`), `explicitApi()`, `api(project(":permission-core"))`,
package `dev.lowtide.permission.<tên>`, publish như core. `commonMain` có object + `internal expect fun <tên>Handler()`;
`androidMain` trả handler thật; `iosMain` trả một handler iOS rỗng (interface `IosPermissionHandler : PermissionHandler`
trống trong core iosMain), sẽ được thay ở vòng thiết kế iOS.

| Module / object | `requestedPermissions` | `isAvailable` | `isRestricted` | `grantedStatus` |
|---|---|---|---|---|
| `permission-camera` / `CameraPermission` | `CAMERA` | `FEATURE_CAMERA_ANY` | `DevicePolicyManager.getCameraDisabled(null)` | `CAMERA` granted → `Granted` |
| `permission-microphone` / `MicrophonePermission` | `RECORD_AUDIO` | `FEATURE_MICROPHONE` | `UserManager.hasUserRestriction(DISALLOW_UNMUTE_MICROPHONE)` | `RECORD_AUDIO` granted → `Granted` |
| `permission-notifications` / `NotificationsPermission` | API ≥ 33: `POST_NOTIFICATIONS`; dưới 33: `[]` | luôn có | không | `NotificationManagerCompat.areNotificationsEnabled()` → `Granted` (mọi API) |
| `permission-location` / `LocationPermission` (foreground) | `ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION` (luôn cả hai) | `FEATURE_LOCATION` | `UserManager.hasUserRestriction(DISALLOW_SHARE_LOCATION)` | FINE → `Granted`; chỉ COARSE → `Limited(ApproximateLocation)` |

`Limited(ApproximateLocation)` gọi `request` lại thì launch cả hai quyền, hệ thống hiện hộp thoại nâng lên precise.
Notifications dùng `androidx.core` (`NotificationManagerCompat`); `androidx.activity` đã kéo nó vào.

### Tài liệu công khai

- KDoc `PermissionStatus.Restricted`: Android trả khi có tín hiệu chính sách công khai (camera bị tắt, chia sẻ vị trí bị
  cấm, micro bị khoá), không đọc được khoá riêng từng quyền.
- KDoc `PermissionStatus.NotDetermined`: Android gồm cả lần đầu dismiss **và** lần đầu bị chính sách khoá không UI.
- README: ví dụ dependency theo module, nhắc app tự khai `<uses-permission>`.

### Sample

`sample/shared` liệt kê `listOf(CameraPermission, MicrophonePermission, NotificationsPermission, LocationPermission)` thay
cho `Permission.entries`, phụ thuộc bốn module. `SampleApp` nhận `PermissionController` làm tham số: Android (`Application`
mới gọi `install`) truyền controller thật, iOS truyền `FakePermissionController` tới khi có iOS. `FakePermissionController`
đổi sang `Map` theo object. `sample/androidApp` manifest khai bốn quyền.

## Kiểm thử

Robolectric `@Config(sdk = [35])` trong `permission-core/androidHostTest` cho controller, dùng một handler giả trong test;
mỗi module một test ánh xạ handler. Đặt trạng thái bằng `shadowOf(application).grantPermissions/denyPermissions`,
`ShadowPackageManager.setShouldShowRequestPermissionRationale`, trả kết quả qua `dispatchRequestPermissionsResult` như test
requester. Các tình huống chính:

- Bảy nhánh `status()`; thứ tự ưu tiên Unavailable → Restricted → granted.
- Lần đầu từ chối (rationale sau = `true`) → `Denied`, cờ bật; lần hai (rationale sau = `false`) → `PermanentlyDenied`.
- Lần đầu dismiss (không cấp, rationale trước/sau `false`) → `NotDetermined`, cờ không bật.
- `PermanentlyDenied` mà cấp được khi request lại → `Granted` (cờ lỗi thời tự sửa).
- Kết quả `null` từ requester → không ghi cờ.
- Thiếu khai báo manifest → `IllegalStateException`.
- Notifications dưới 33 (`@Config(sdk = [32])`): không launch; tắt → `PermanentlyDenied`.
- Location chỉ COARSE → `Limited(ApproximateLocation)`.
- `install` hai lần trả cùng controller.

## Để lại cho người làm (quyết định của mình, sửa được)

- Tên `AndroidPermissionHandler`, `IosPermissionHandler`, `PermissionModuleApi`, các object, file prefs, key cờ
  (`camera`, `microphone`, `notifications`, `location`).
- Build file bốn module chép theo `permission-core` (repo chưa có build-logic); gom thành convention plugin là tuỳ người làm.
- Rationale khi không có Activity started coi là `false` (có thể đọc thành `NotDetermined` thay vì `Denied` trong khoảnh khắc
  app ở nền; lần resume sau đọc lại đúng).
- `PermissionsAndroid.requester` giữ `internal` như hiện tại.
- Module dùng `NotificationManagerCompat`/`ContextCompat` tự khai `androidx.core` (core chỉ có `androidx.activity` dạng
  `implementation`, không lộ sang module khác); mỗi module opt-in `PermissionModuleApi` trong compiler options.
- `handler` của một `Permission` không phải `AndroidPermissionHandler` trên Android → `IllegalStateException` rõ ràng.
