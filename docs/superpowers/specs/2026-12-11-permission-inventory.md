# Kiểm kê toàn bộ quyền runtime: Android 17 (API 37) và iOS 27.2

Ngày 2026-12-11. Mục tiêu người dùng đặt: thư viện phủ **mọi** quyền runtime của hai nền tảng. Khai báo (manifest,
`Info.plist`, entitlement, capability) là việc của app; thư viện đọc trạng thái và hiện prompt.

## Cách lấy danh sách

- Android: `adb -s emulator-5554 shell pm list permissions -g -d` trên emulator API 37 (Android 17) — danh sách quyền
  `dangerous` thật của bản build, không phải từ bài viết. Đối chiếu với `android.jar` của `android-37.2`.
- iOS: grep header `.h` và `.swiftinterface` trong `iPhoneOS27.2.sdk` tìm `authorizationStatus`, `requestAuthorization`,
  `requestAccess`; kiểm framework nào có header Objective-C (Kotlin/Native chỉ gọi được ObjC, không gọi được API chỉ
  có Swift).
- Trang chính thức: [Contact picker](https://developer.android.com/about/versions/17/features/contact-picker),
  [Local network permission](https://developer.android.com/privacy-and-security/local-network-permission).

## Android: 45 quyền framework `dangerous` + 219 quyền Health Connect

| Quyền | Trạng thái |
|---|---|
| CAMERA, RECORD_AUDIO, POST_NOTIFICATIONS | có (v1) |
| ACCESS_FINE/COARSE/BACKGROUND_LOCATION | có |
| READ_MEDIA_IMAGES/VIDEO/VISUAL_USER_SELECTED, READ_MEDIA_AUDIO, READ_EXTERNAL_STORAGE | có |
| READ/WRITE_CONTACTS, READ/WRITE_CALENDAR | có |
| BLUETOOTH_SCAN, BLUETOOTH_CONNECT, NEARBY_WIFI_DEVICES, ACTIVITY_RECOGNITION | có |
| READ_PHONE_STATE, READ_PHONE_NUMBERS, CALL_PHONE, ANSWER_PHONE_CALLS | có |
| SEND_SMS, READ_SMS, RECEIVE_SMS, READ_CALL_LOG, BODY_SENSORS | có |
| **ACCESS_LOCAL_NETWORK** (API 37, target ≥ 37, nhóm NEARBY_DEVICES) | **thiếu** |
| **BLUETOOTH_ADVERTISE**, **UWB_RANGING**, **RANGING** (API 36) | **thiếu** |
| **ACCESS_MEDIA_LOCATION**, **WRITE_EXTERNAL_STORAGE** (≤ 28) | **thiếu** |
| **GET_ACCOUNTS** | **thiếu** |
| **WRITE_CALL_LOG**, **PROCESS_OUTGOING_CALLS** (deprecated) | **thiếu** |
| **ADD_VOICEMAIL**, **USE_SIP** (deprecated), **ACCEPT_HANDOVER** | **thiếu** |
| **RECEIVE_MMS**, **RECEIVE_WAP_PUSH**, **READ_CELL_BROADCASTS** | **thiếu** |
| **BODY_SENSORS_BACKGROUND** / `health.READ_HEALTH_DATA_IN_BACKGROUND` | **thiếu** |
| `health.*` (219: ~105 loại dữ liệu × đọc/ghi, MEDICAL_DATA_*, HISTORY, IN_BACKGROUND) | **thiếu** → `permission-health` |

Không phải quyền: Contact Picker Android 17 (`ACTION_PICK_CONTACTS`, trả session URI chỉ đọc các trường đã chọn,
không có quyền hay trạng thái "partial" mới) — cùng loại với photo picker, nằm ngoài "xin quyền". Quyền đặc biệt
(overlay, exact alarm, all-files, usage stats, battery optimization, install packages, notification listener,
accessibility, DND, write settings, full-screen intent) không có dialog runtime, phải mở trang Settings.

## iOS 27.2: framework có API trạng thái/xin quyền

| Framework | API | ObjC? | Trạng thái |
|---|---|---|---|
| AVFoundation (camera, mic), UserNotifications, CoreLocation, Photos, Contacts, EventKit, CoreBluetooth, CoreMotion, MediaPlayer, Speech, AppTrackingTransparency | | có | có |
| Intents — Siri, Focus | | có | đang làm |
| HomeKit, HealthKit | | có | đang làm |
| AVFAudio — Personal Voice (`AVSpeechSynthesizer.personalVoiceAuthorizationStatus`) | | có | **thiếu** |
| GameKit — danh sách bạn (`GKLocalPlayer.loadFriendsAuthorizationStatus`) | | có | **thiếu** |
| ImageCaptureCore — máy ảnh ngoài (contents / control authorization) | | có | **thiếu** |
| PassKit — iOS 26 `PKPassLibrary` capability `backgroundAddPasses` | | có | **thiếu** |
| SensorKit (entitlement nghiên cứu) | | có | **thiếu** |
| SafetyKit — phát hiện tai nạn/khẩn cấp (entitlement) | | có | **thiếu** |
| CoreTelephony — iOS 27 `CTCellularPlanStatus` theo số điện thoại | | có | **thiếu** |
| CoreLocation — vị trí chính xác tạm thời (`requestTemporaryFullAccuracyAuthorization`) | | có | **thiếu** |
| Photos — `addOnly` | | có | **thiếu** |
| LocalAuthentication — Face ID (không có API trạng thái; suy ra từ `canEvaluatePolicy` + cờ đã hỏi) | | có | **thiếu** |
| Network — Local Network (không có API; suy ra từ NWBrowser `PolicyDenied`) | | có | **thiếu** |
| AlarmKit (iOS 26), WorkoutKit, FinanceKit, FamilyControls, MusicKit, Messages (critical messaging), TrustInsights (iOS 27), WiFiInfrastructure (iOS 27) | | **chỉ Swift** | **thiếu, cần cầu Swift** |
| NearbyInteraction | không có API trạng thái, prompt cần token của thiết bị kia | — | không làm được độc lập |
| ExposureNotification, AddressBook, AssetsLibrary, Accounts, StoreKit `SKCloudService` | deprecated / thay bằng framework đã có | — | bỏ |
