# Thêm các quyền còn lại (nhóm A, B, C)

Ngày: 2026-12-11. Nền: `docs/research/reports/Khảo sát quyền Android iOS KMP.md` (bảng quyền Android, bảng quyền iOS,
"Bẫy delegate", bảng ánh xạ khái niệm), thiết kế Android `2026-12-10-android-permission-controller-design.md`, thiết kế iOS
`2026-12-10-ios-permission-controller-design.md` (cả hai đã làm xong, bốn module v1 chạy trên máy).

Người dùng thấy thư viện mới có bốn quyền và bảo "làm hết đi". Danh sách nhóm A/B/C bên dưới do người thiết kế đề xuất,
người dùng chốt "thêm cả nhóm C". Cách làm (module, ánh xạ trạng thái, thay đổi core) là **quyết định của người thiết kế**,
ghi lý do để duyệt lại.

## Mục đích

App dùng thư viện xin được mọi quyền runtime phổ biến của hai nền tảng qua cùng một `PermissionController`, với bảy
`PermissionStatus` như bốn quyền v1. Quyền chỉ có ở một nền tảng vẫn viết được trong `commonMain`: nền tảng kia trả một
trạng thái có nghĩa thay vì không compile.

- Mục tiêu: 14 module mới và location "Always" trong `permission-location`; mỗi quyền đọc đúng trạng thái framework, hiện
  prompt khi còn hiện được, không bao giờ treo; sample trên cả hai nền tảng liệt kê đủ.
- Không làm: HealthKit, HomeKit, Siri, Focus (cần entitlement/capability); Local Network, Nearby Interaction, Face ID
  (không có API đọc trạng thái); special access Android (overlay, exact alarm, pin… — không có dialog, hợp với API
  riêng); picker không cần quyền (photo picker, contacts picker, `presentLimitedLibraryPicker`); calendar write-only theo
  yêu cầu riêng; `statusFlow`; xin nhiều quyền một lúc.
- Phản mục tiêu: `request()` treo (moko #177); core import framework quyền nào đó (ITMS-90683); một app phải khai báo
  quyền Play hạn chế (SMS, call log) chỉ vì dùng một module khác; quyền không tồn tại trên nền tảng báo là "denied".

## Danh sách

| Module | Object | Android | iOS |
|---|---|---|---|
| `permission-photos` | `PhotosPermission` | 34+: `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_VISUAL_USER_SELECTED`; 33: hai quyền đầu; ≤ 32: `READ_EXTERNAL_STORAGE` | `PHPhotoLibrary` `.readWrite` |
| `permission-contacts` | `ContactsPermission` | `READ_CONTACTS`, `WRITE_CONTACTS` | `CNContactStore` `.contacts` |
| `permission-calendar` | `CalendarPermission` | `READ_CALENDAR`, `WRITE_CALENDAR` | `EKEventStore` `.event`, full access |
| `permission-reminders` | `RemindersPermission` | không có → `Unavailable` | `EKEventStore` `.reminder`, full access |
| `permission-bluetooth` | `BluetoothPermission` | 31+: `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`; ≤ 30: `ACCESS_FINE_LOCATION` | `CBManager.authorization` |
| `permission-motion` | `MotionPermission` | 29+: `ACTIVITY_RECOGNITION`; ≤ 28: không gate → `Granted` | `CMMotionActivityManager` |
| `permission-media-library` | `MediaLibraryPermission` | 33+: `READ_MEDIA_AUDIO`; ≤ 32: `READ_EXTERNAL_STORAGE` | `MPMediaLibrary` |
| `permission-speech` | `SpeechPermission` | không có quyền riêng → `Granted` | `SFSpeechRecognizer` |
| `permission-tracking` | `TrackingPermission` | không có quyền runtime → `Granted` | `ATTrackingManager` |
| `permission-location` | `LocationAlwaysPermission` (thêm) | `ACCESS_BACKGROUND_LOCATION` sau foreground; ≤ 28: theo foreground | `requestAlwaysAuthorization` sau When-In-Use |
| `permission-phone` | `PhoneStatePermission`, `PhoneNumbersPermission`, `CallPhonePermission`, `AnswerPhoneCallsPermission` | `READ_PHONE_STATE`, `READ_PHONE_NUMBERS` (26+), `CALL_PHONE`, `ANSWER_PHONE_CALLS` (26+) | `Unavailable` |
| `permission-sms` | `SendSmsPermission`, `ReadSmsPermission`, `ReceiveSmsPermission` | `SEND_SMS`, `READ_SMS`, `RECEIVE_SMS` | `Unavailable` |
| `permission-call-log` | `CallLogPermission` | `READ_CALL_LOG` | `Unavailable` |
| `permission-body-sensors` | `BodySensorsPermission` | `BODY_SENSORS`; 36+ với targetSdk ≥ 36: `android.permission.health.READ_HEART_RATE` | `Unavailable` |
| `permission-nearby-wifi` | `NearbyWifiPermission` | 33+: `NEARBY_WIFI_DEVICES`; ≤ 32: `ACCESS_FINE_LOCATION` | `Unavailable` |

## Các hướng đã cân nhắc

**Chia module.** (a) Một module lớn cho mọi quyền: iOS link mọi framework, Apple quét binary và đòi purpose string của
từng framework (ITMS-90683) — loại. **(b) Một module mỗi framework iOS** (quy tắc đã có), **và với nhóm chỉ-Android, một
module mỗi vùng Play policy** — chọn. SMS và call log là quyền `hardRestricted`, Play chỉ cho app là handler mặc định; tách
riêng để một app gọi điện không vô tình kéo theo SMS. Các quyền điện thoại còn lại cùng một vùng nên chung
`permission-phone`, mỗi quyền một object, vì app khai báo `<uses-permission>` theo từng quyền và controller kiểm khai báo
theo quyền được xin. (c) Mỗi quyền Android một module: 9 module cho 9 quyền chỉ-Android, không lợi gì vì Android không
có vấn đề framework — loại.

**Quyền chỉ có ở một nền tảng.** (a) Không có object trên nền tảng kia (`expect` chỉ một phía): app không viết được UI
chung trong `commonMain` — loại. **(b) Object có ở cả hai, nền tảng kia trả trạng thái có nghĩa** — chọn, theo KDoc
`Unavailable` hiện có: thiếu khả năng → `Unavailable` (reminders trên Android, nhóm C trên iOS); nền tảng không gate tính
năng → `Granted` (tracking, speech trên Android; motion dưới API 29); quyền đổi tên theo API → ánh xạ sang quyền thay thế
(Bluetooth ≤ 30 và Wi-Fi lân cận ≤ 32 dùng `ACCESS_FINE_LOCATION`). Speech trên Android là `Granted` vì nhận dạng giọng nói
chỉ cần micro, mà micro là `MicrophonePermission` riêng — giống iOS, nơi quyền speech cũng không bao gồm micro.

**Location Always: một bước hay hai bước.** iOS cho gọi `requestAlwaysAuthorization` từ `notDetermined` (hiện prompt
When-In-Use rồi cấp "Always tạm"), Android 30+ thì bắt buộc foreground trước và background là trang Settings riêng.
**Chọn hai bước trên cả hai nền tảng:** `request(LocationAlwaysPermission)` khi chưa có foreground chỉ xin foreground và
trả `Limited(ForegroundLocationOnly)`; lần gọi sau mới xin background. Một hành vi cho cả hai nền tảng, không nối dialog
với trang Settings ngay lập tức (Google dặn xin background riêng, có giải thích), và tránh "Always tạm" của iOS có thể tụt.

## Thiết kế

### Thay đổi core (Android, `@PermissionModuleApi`)

1. `requestedPermissions(sdkInt: Int)` thành `requestedPermissions(context: Context, sdkInt: Int)`. Body sensors phải đọc
   `applicationInfo.targetSdkVersion` của app lúc chạy. Bốn module v1 và test của chúng đổi theo (chưa phát hành, nên
   không phá ai).
2. Thêm `public val prerequisite: Permission? get() = null` vào `AndroidPermissionHandler`. Khi khác null và trạng thái
   của prerequisite không phải `Granted`/`Limited`:
   - `status()` trả trạng thái của prerequisite (Denied, PermanentlyDenied, Restricted, Unavailable, NotDetermined đều
     đúng nghĩa với người gọi: chưa có foreground thì chưa có gì);
   - `request()` chạy `request(prerequisite)` (cùng mutex, cờ và luồng của prerequisite), rồi trả `status()` của quyền
     gốc — sau khi có foreground đó là `Limited(ForegroundLocationOnly)`.
   Chỉ `LocationAlwaysPermission` dùng. iOS không cần: Core Location tự có trạng thái `authorizedWhenInUse`.

3. **Chỉ xin phần app đã khai báo.** Thêm `public fun requiredPermissions(context: Context, sdkInt: Int): List<String>`
   vào `AndroidPermissionHandler`, mặc định bằng `requestedPermissions`. Controller:
   - `requireDeclared` chỉ kiểm `requiredPermissions` (thiếu → ném như cũ);
   - danh sách gửi vào dialog và dùng cho rationale là `requestedPermissions` **lọc theo manifest**;
   - core cung cấp helper `declaredPermissions(context): Set<String>` (đọc `GET_PERMISSIONS` một lần, cache theo
     process) để handler dùng trong `grantedStatus`: một quyền không khai báo không bao giờ chặn `Granted`.
   Lý do: app chỉ đọc ảnh không phải khai `READ_MEDIA_VIDEO` (Play hạn chế), app chỉ đọc danh bạ không phải khai
   `WRITE_CONTACTS`, app chỉ kết nối Bluetooth không phải khai `BLUETOOTH_SCAN`. Bốn module v1 giữ mặc định (mọi quyền đều
   bắt buộc), trừ khi việc lọc làm chúng gọn hơn.

   | Object | Bắt buộc | Tuỳ chọn (xin nếu có khai báo) | `Granted` khi |
   |---|---|---|---|
   | Photos 33+ | ít nhất một trong IMAGES/VIDEO | còn lại; 34+: USER_SELECTED | mọi quyền IMAGES/VIDEO đã khai đều được cấp; chỉ USER_SELECTED → `Limited(SelectedPhotos)` |
   | Contacts | READ_CONTACTS | WRITE_CONTACTS | READ được cấp |
   | Calendar | READ_CALENDAR hoặc WRITE_CALENDAR | còn lại | READ được cấp; chỉ WRITE → `Limited(WriteOnlyCalendar)` |
   | Bluetooth 31+ | ít nhất một trong SCAN/CONNECT | còn lại | mọi quyền đã khai đều được cấp |

   "Ít nhất một trong" nghĩa là `requiredPermissions` trả rỗng khi một trong số đó có khai báo, và trả cả nhóm (để thông báo
   lỗi nêu tên) khi không cái nào có.

Core iOS không đổi: `IosPermissionHandler` (`usageDescriptionKeys`, `status`, `canPrompt`, `prompt`) đủ cho mọi quyền mới.

### Ánh xạ trạng thái

Quy tắc chung giữ nguyên: thứ tự Android `Unavailable` → `Restricted` → grant → (dialog) → rationale → cờ; iOS ánh xạ
theo tên case, case lạ → `PermanentlyDenied` + `NSLog`, giống camera.

| Object | `Granted` | `Limited` | Ghi chú riêng |
|---|---|---|---|
| Photos | Android: IMAGES và VIDEO (≤ 32: READ_EXTERNAL_STORAGE); iOS `authorized` | Android 34+: chỉ USER_SELECTED; iOS `limited` → `SelectedPhotos` | Android: `Limited` vẫn xin lại được (dialog "chọn thêm"); iOS: `Limited` không prompt (không làm picker) |
| Contacts | Android READ_CONTACTS; iOS `authorized` | iOS 18 `limited` → `SelectedContacts` | iOS `Limited` không prompt |
| Calendar | Android READ_CALENDAR; iOS `fullAccess` | Android chỉ WRITE; iOS `writeOnly` → `WriteOnlyCalendar` | iOS `canPrompt` thêm `Limited(WriteOnlyCalendar)` (`requestFullAccessToEvents` hiện prompt nâng cấp một lần; lần sau completion trả ngay, không treo) |
| Reminders | iOS `fullAccess` | — | iOS `writeOnly` không tồn tại cho reminder; case đó → `PermanentlyDenied` + log |
| Bluetooth | Android SCAN và CONNECT (≤ 30: FINE); iOS `allowedAlways` | — | Android `isAvailable` = `FEATURE_BLUETOOTH`. iOS: Bluetooth tắt/unsupported **không** phải trạng thái quyền, không bao giờ `Unavailable` |
| Motion | Android ACTIVITY_RECOGNITION (≤ 28 luôn); iOS `authorized` | — | iOS `isActivityAvailable() == false` → `Unavailable` |
| Media library | Android READ_MEDIA_AUDIO (≤ 32: READ_EXTERNAL_STORAGE); iOS `authorized` | — | iOS enum khai `denied` trước `restricted`: ánh xạ theo tên |
| Speech | Android luôn; iOS `authorized` | — | iOS enum khai `denied` trước `restricted` |
| Tracking | Android luôn; iOS `authorized` | — | iOS chỉ prompt khi `applicationState == Active` (như location); không active → trả trạng thái hiện tại, không gọi API |
| Location Always | Android BACKGROUND; iOS `authorizedAlways` | foreground có, background chưa → `ForegroundLocationOnly` | Độ chính xác là việc của `LocationPermission`; Always + approximate vẫn là `Granted` |
| Phone ×4, SMS ×3, CallLog | quyền tương ứng | — | `isAvailable` = `FEATURE_TELEPHONY` cho gọi/nhận cuộc gọi và SMS; `READ_PHONE_STATE`/`READ_PHONE_NUMBERS` không kiểm phần cứng. `READ_PHONE_NUMBERS`, `ANSWER_PHONE_CALLS` dưới 26 → `Unavailable` |
| Body sensors | quyền đang dùng (BODY_SENSORS hoặc READ_HEART_RATE) | — | Chọn quyền theo `SDK_INT ≥ 36 && targetSdkVersion ≥ 36` |
| Nearby Wi-Fi | NEARBY_WIFI_DEVICES (≤ 32: FINE) | — | `isAvailable` = `FEATURE_WIFI` |

### Handler iOS theo cách hiện prompt

| Kiểu | Quyền | `prompt()` trả về khi |
|---|---|---|
| Completion handler | Photos, Contacts, Calendar, Reminders, Media library, Speech, Tracking | completion được gọi (bọc `suspendCancellableCoroutine`, resume một lần, như camera) |
| Tác dụng phụ + delegate | Bluetooth | tạo `CBCentralManager` (giữ trong field tới khi xong, delegate giữ mạnh) và chờ tới khi `CBManager.authorization != notDetermined`, kiểm ở mỗi `centralManagerDidUpdateState` **và** poll 0,5 s một lần (Calf cho thấy callback không chắc bắn lại sau khi người dùng trả lời). Không timeout: prompt luôn hiện khi `notDetermined` và key có mặt |
| Tác dụng phụ + handler | Motion | gọi `queryActivityStartingFromDate(now, now, mainQueue)`; handler bắn sau khi người dùng trả lời (kể cả bị từ chối, kèm error); thêm poll `authorizationStatus()` 0,5 s làm dự phòng |
| Delegate location | Location Always | xem dưới |

Info.plist keys: Photos `NSPhotoLibraryUsageDescription`; Contacts `NSContactsUsageDescription`; Calendar
`NSCalendarsFullAccessUsageDescription`; Reminders `NSRemindersFullAccessUsageDescription`; Bluetooth
`NSBluetoothAlwaysUsageDescription`; Motion `NSMotionUsageDescription`; Media library `NSAppleMusicUsageDescription`;
Speech `NSSpeechRecognitionUsageDescription`; Tracking `NSUserTrackingUsageDescription`; Location Always
`NSLocationWhenInUseUsageDescription` và `NSLocationAlwaysAndWhenInUseUsageDescription`. Nhóm C trên iOS: không key, status
`Unavailable`, `canPrompt` mặc định nên controller không bao giờ gọi `prompt()`.

### Location Always trên iOS

- `status()`: `notDetermined` → `NotDetermined`; `authorizedWhenInUse` → `Limited(ForegroundLocationOnly)`;
  `authorizedAlways` → `Granted`; `denied` → `PermanentlyDenied`; `restricted` → `Restricted`.
- `canPrompt`: `NotDetermined` (bước 1: `requestWhenInUseAuthorization`, chờ bằng `PromptWaiter` y như `LocationPermission`);
  `Limited(ForegroundLocationOnly)` khi trong process này chưa gọi `requestAlwaysAuthorization` (bước 2).
- Bước 2 là chỗ rủi ro: chọn "Keep Only While Using" thì **không có callback**, và Apple chỉ hiện prompt Always một lần mỗi
  lần cài; trên iOS 27.2 prompt location không bắn resign/become active (phát hiện của vòng iOS). Hướng xử lý, **phải kiểm
  trên simulator trước khi chốt code**:
  1. Đo xem prompt nâng cấp Always có bắn `WillResignActive`/`DidBecomeActive` không. Có → dùng `PromptWaiter` như cũ,
     cộng một giới hạn ngắn (1 giây) cho trường hợp không có resign nào, tức là Apple không hiện prompt.
  2. Không → `prompt()` bước 2 chờ delegate tối đa 10 giây rồi trả. Kết quả sai duy nhất có thể xảy ra là trả
     `Limited(ForegroundLocationOnly)` khi prompt còn hiện; lần `status()` sau đọc đúng. Không bao giờ treo.
- **Kết quả đo (2026-12-11, iPhone 17 simulator, iOS 27.2) → nhánh 1.** Prompt nâng cấp Always **có** bắn
  `WillResignActive` (~0,5 s sau `requestAlwaysAuthorization`) và `DidBecomeActive` khi người dùng chọn; chọn "Keep Only
  While Using" không có callback delegate nào (chỉ callback lúc tạo manager). Lần khởi động sau, Apple không hiện prompt:
  không resign, không callback. Nên bước 2 dùng `PromptWaiter` (resign rồi active → xong; delegate đổi → xong) cộng giới
  hạn **2 giây** không có resign → coi như Apple không hiện prompt, trả ngay. Không cần chờ 10 giây.
- Cờ "đã gọi Always trong process này" chặn bước 2 ở mọi lần gọi sau trong cùng process: `canPrompt` false, trả ngay. Chỉ
  lần đầu sau mỗi lần khởi động app mới có thể chờ (tối đa 10 giây ở nhánh 2). Việc chờ giữ mutex của controller như mọi
  prompt khác, vì iOS chỉ hiện một alert mỗi lúc; 10 giây là giới hạn chấp nhận được cho một lần mỗi lần chạy. Không dùng
  `UserDefaults` để nhớ giữa các lần chạy (cần privacy manifest).
- `LocationPermission` và `LocationAlwaysPermission` dùng chung một `CLLocationManager` + delegate trong module (một
  delegate báo cho cả hai waiter); cách gom là việc của người làm.

### Location Always trên Android

`requestedPermissions`: 29+ `[ACCESS_BACKGROUND_LOCATION]`; ≤ 28 `[ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION]` (foreground
đã bao gồm background). `prerequisite = LocationPermission`. `grantedStatus`: 29+ BACKGROUND → `Granted`, ngược lại
foreground có → `Limited(ForegroundLocationOnly)`; ≤ 28 foreground có → `Granted`. Cờ riêng `location_always`. Từ chối
background vẫn đọc là `Limited(ForegroundLocationOnly)` (controller dừng ở `grantedStatus` khác null), giống iOS khi chọn
"Keep Only While Using"; `Limited` không nằm trong danh sách bỏ qua của `request()`, nên gọi lại vẫn xin (Android 30+ mở
trang Settings). Không đổi thuật toán.

### Khai báo manifest và quyền bị Play hạn chế

Không module nào tự khai `<uses-permission>` (giữ quyết định Android). README có bảng khai báo cho từng object, kể cả
`maxSdkVersion` (`READ_EXTERNAL_STORAGE` → 32, `ACCESS_FINE_LOCATION` cho Bluetooth → 30 nếu app không cần location).
SMS và call log là `hardRestricted`: cài từ Play mà không phải handler mặc định thì hệ thống từ chối không dialog. Người
làm kiểm trên emulator xem trường hợp này đọc ra gì; nếu đọc là `NotDetermined` mãi, ghi vào KDoc (không thêm API đọc
whitelist, vì `getWhitelistedRestrictedPermissions` cần quyền hệ thống).

### Sample và tài liệu

`SampleApp` liệt kê mọi object (danh sách cuộn được); `sample/androidApp` khai mọi `<uses-permission>`; `Info.plist` của
`sample/iosApp` có mọi key ở trên. README: bảng module, khai báo Android, key iOS, trạng thái của quyền chỉ-một-nền-tảng.

## Test

- Mỗi module: test ánh xạ thuần (`xxxStatusOf(raw)`) cho mọi case iOS kể cả case lạ; Robolectric cho handler Android
  (`requestedPermissions` theo API, grant/limited, `isAvailable`); test `Unavailable`/`Granted` cho nền tảng không có quyền.
- Core: `prerequisite` — status trả trạng thái prerequisite khi chưa có foreground; request chỉ xin prerequisite rồi trả
  `Limited(ForegroundLocationOnly)`; khi đã có foreground thì xin quyền gốc. Khai báo một phần — thiếu quyền bắt buộc
  thì ném; thiếu quyền tuỳ chọn thì dialog chỉ nhận phần đã khai và `Granted` không đòi phần thiếu.
- iOS: Bluetooth và Motion waiter (poll kết thúc khi status đổi; callback và poll cùng bắn chỉ resume một lần; huỷ tháo
  người chờ); Location Always bước 2 (trả khi delegate đổi; trả sau timeout nếu phải dùng nhánh 2).
- Máy thật/ảo: simulator iOS 27.2 cho photos, contacts, calendar, reminders, speech, tracking, location always, bluetooth,
  media library (motion không có trên simulator → `Unavailable` là kết quả đúng); emulator `emulator-5554` cho các quyền
  Android, gồm thử SMS/call log hardRestricted.

## Quyết định sau vòng đọc thử (của người thiết kế)

Một người đọc thử chỉ ra ba chỗ mâu thuẫn; cả ba được chốt ở trên: (1) Android Always bị từ chối background đọc là
`Limited(ForegroundLocationOnly)`, không phải `Denied`; (2) iOS Always bước 2 chỉ một lần mỗi process, chờ tối đa 10 giây
khi giữ mutex; (3) object nhiều quyền chỉ bắt khai báo phần cốt lõi, phần còn lại xin khi app có khai (thay đổi core số 3).

## Để người làm quyết

Tên file, cách gom handler iOS dùng chung (EventKit cho calendar/reminders là hai module riêng nhưng cùng framework — mỗi
module tự giữ `EKEventStore` riêng), có gom build file thành convention plugin không (14 module mới), thứ tự làm, khoảng
poll cụ thể (0,5 s là gợi ý).
