# Các quyền còn lại sau kiểm kê

Ngày 2026-12-11. Nguồn: `2026-12-11-permission-inventory.md`. Người dùng: "mục tiêu là phải cover hết được các permission
của android và ios". Khai báo (manifest, `Info.plist`, entitlement) là việc của app; KDoc mỗi object ghi đủ.
Quy ước chung giữ như các module trước: object (hoặc class khi quyền có tham số), `expect fun xxxHandler()`, hàm ánh xạ
thuần cho iOS, giá trị lạ → PermanentlyDenied + NSLog, quyền không tồn tại trên nền tảng → Unavailable, quyền nền tảng
không gate → Granted. "Hard-restricted" (Play) ghi như SMS/call log hiện có.

## Health (bổ sung cho `2026-12-11-entitlement-permissions-design.md`)

- `HealthDataType` phủ **mọi** loại dữ liệu Health Connect có quyền `READ_`/`WRITE_` trên API 37 (danh sách thật:
  `docs/superpowers/specs/health-permissions-api37.txt`), cộng loại chỉ HealthKit có. Mỗi giá trị khai
  `androidName: String?` (phần sau `READ_`/`WRITE_`) và ánh xạ HealthKit (có thể nhiều `HKObjectType`, có thể không có).
  Loại không có trên nền tảng đang chạy bị bỏ khỏi yêu cầu; nếu sau khi bỏ không còn gì → Unavailable.
- Medical records: Android `READ_MEDICAL_DATA_*` / `WRITE_MEDICAL_DATA` ↔ iOS clinical types
  (`HKClinicalTypeIdentifier…`, chỉ đọc, entitlement `com.apple.developer.healthkit.access` = `health-records`, key
  `NSHealthClinicalHealthRecordsShareUsageDescription`).
- `HealthBackgroundPermission` (object): Android 34+ `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND`; iOS
  Granted (background delivery không có prompt riêng; cần entitlement `com.apple.developer.healthkit.background-delivery`).
- `HealthHistoryPermission` (object): Android 34+ `READ_HEALTH_DATA_HISTORY`; iOS Granted (HealthKit không giới hạn
  30 ngày).

## Android — thêm vào module có sẵn

| Object | Module | Android | iOS |
|---|---|---|---|
| `BluetoothAdvertisePermission` | bluetooth | 31+ `BLUETOOTH_ADVERTISE`; ≤ 30 Granted | như `BluetoothPermission` (cùng `CBManager.authorization`) |
| `MediaLocationPermission` | photos | 29+ `ACCESS_MEDIA_LOCATION`, prerequisite `PhotosPermission`; ≤ 28 Granted khi Photos có | như `PhotosPermission` (vị trí đi kèm quyền thư viện) |
| `PhotosAddOnlyPermission` | photos | 29+ Granted (MediaStore insert không cần quyền); ≤ 28 `WRITE_EXTERNAL_STORAGE` | `PHAccessLevelAddOnly`, key `NSPhotoLibraryAddUsageDescription` |
| `GetAccountsPermission` | contacts | `GET_ACCOUNTS` | Unavailable |
| `WriteCallLogPermission` | call-log | `WRITE_CALL_LOG` (hard-restricted) | Unavailable |
| `AddVoicemailPermission` | phone | `com.android.voicemail.permission.ADD_VOICEMAIL` | Unavailable |
| `UseSipPermission` | phone | `USE_SIP` (KDoc: SIP API deprecated) | Unavailable |
| `AcceptHandoverPermission` | phone | 28+ `ACCEPT_HANDOVER`; ≤ 27 Unavailable | Unavailable |
| `ProcessOutgoingCallsPermission` | phone | `PROCESS_OUTGOING_CALLS` (deprecated, hard-restricted) | Unavailable |
| `ReceiveMmsPermission`, `ReceiveWapPushPermission` | sms | `RECEIVE_MMS`, `RECEIVE_WAP_PUSH` (hard-restricted) | Unavailable |
| `ReadCellBroadcastsPermission` | sms | `android.permission.READ_CELL_BROADCASTS` | Unavailable |
| `BodySensorsBackgroundPermission` | body-sensors | 33–35 hoặc target < 36: `BODY_SENSORS_BACKGROUND`; 36+ & target ≥ 36: `health.READ_HEALTH_DATA_IN_BACKGROUND`; ≤ 32: như `BodySensorsPermission`. Prerequisite `BodySensorsPermission` | Unavailable |

## Module mới

| Module | Object | Android | iOS |
|---|---|---|---|
| `permission-storage` | `WriteExternalStoragePermission` | ≤ 28 `WRITE_EXTERNAL_STORAGE`; 29+ Granted (scoped storage) | Granted (sandbox) |
| `permission-ranging` | `UwbRangingPermission` | 31+ `UWB_RANGING`, thiếu `FEATURE_UWB` → Unavailable; ≤ 30 Unavailable | Unavailable (NearbyInteraction: không API trạng thái, prompt cần token thiết bị kia) |
| `permission-ranging` | `RangingPermission` | 36+ `RANGING`; ≤ 35 Unavailable | Unavailable (như trên) |
| `permission-local-network` | `LocalNetworkPermission` | 37+ & target ≥ 37 `ACCESS_LOCAL_NETWORK`; còn lại Granted | xem dưới |
| `permission-biometrics` | `BiometricsPermission` | Granted (`USE_BIOMETRIC` là quyền thường); không phần cứng / chưa enroll (`BiometricManager`, API 29+) → Unavailable | xem dưới |
| `permission-personal-voice` | `PersonalVoicePermission` | Unavailable | iOS 17+ `AVSpeechSynthesizer.personalVoiceAuthorizationStatus`; `unsupported` → Unavailable |
| `permission-game-center` | `GameCenterFriendsPermission` | Unavailable | `GKLocalPlayer.local.loadFriendsAuthorizationStatus`; chưa đăng nhập Game Center → Unavailable; key `NSGKFriendListUsageDescription` |
| `permission-image-capture` | `ImageCaptureContentsPermission`, `ImageCaptureControlPermission` | Unavailable | `ICDeviceBrowser.contentsAuthorizationStatus` / `controlAuthorizationStatus` (chuỗi `ICAuthorizationStatus…`) |
| `permission-wallet` | `WalletBackgroundPassesPermission` | Unavailable | iOS 26+ `PKPassLibrary.authorizationStatusForCapability(backgroundAddPasses)` |
| `permission-sensorkit` | `SensorKitPermission(sensors: Set<SensorKitSensor>)` | Unavailable | `SRSensorReader(sensor).authorizationStatus`, `requestAuthorizationForSensors`; entitlement `com.apple.developer.sensorkit.reader.allow` |
| `permission-safety` | `CrashDetectionPermission` | Unavailable | `SACrashDetectionManager.authorizationStatus` / `requestAuthorization`; entitlement `com.apple.developer.safetykit` |
| `permission-cellular-plan` | `CellularPlanStatusPermission(phoneNumber: String)` | Unavailable | iOS 27+ `CTCellularPlanStatus.getAuthorizationStatusForPhoneNumber` / `requestAuthorizationForPhoneNumber` |
| `permission-location` | `PreciseLocationPermission(purposeKey: String)` | như `LocationPermission` (FINE là "chính xác") | iOS 14+: chưa có quyền vị trí → trạng thái + prompt của When-In-Use; có quyền + `reducedAccuracy` → Limited(ApproximateLocation), `canPrompt` true, prompt `requestTemporaryFullAccuracyAuthorizationWithPurposeKey`; key `NSLocationTemporaryUsageDescriptionDictionary` chứa `purposeKey`. KDoc: "tạm thời" = tới khi app vào nền lâu/khởi động lại |

### iOS Local Network (không có API trạng thái)

- Cờ `NSUserDefaults` `dev.lowtide.permission.localnetwork.asked`; chưa đặt → NotDetermined, không đụng mạng.
- Probe: `nw_listener` quảng bá + `nw_browser` duyệt loại Bonjour đầu tiên trong `NSBonjourServices` (app khai; thiếu thì
  `request()` ném lỗi như thiếu usage key, cùng `NSLocalNetworkUsageDescription`). Browser `waiting` với
  `kDNSServiceErr_PolicyDenied` (-65570) → PermanentlyDenied; thấy chính dịch vụ của mình → Granted. `status()` cap 2 s,
  không kết luận → NotDetermined; `prompt()` chờ tới khi có kết luận (prompt đang hiện). Hủy listener/browser khi xong.

### iOS Face ID

- Không có API trạng thái. Cờ `dev.lowtide.permission.biometrics.asked`.
- `LAContext.canEvaluatePolicy(deviceOwnerAuthenticationWithBiometrics)`: `biometryType` none → Unavailable; Touch ID /
  Optic ID → Granted khi đánh giá được (không có prompt quyền), chưa enroll → Unavailable; Face ID: lỗi
  `biometryNotAvailable` khi phần cứng có → PermanentlyDenied (người dùng đã tắt cho app); đánh giá được → Granted nếu cờ
  đã đặt, NotDetermined nếu chưa.
- `prompt()`: `evaluatePolicy` với lý do lấy từ giá trị `NSFaceIDUsageDescription`; đặt cờ trước khi gọi; kết quả xác
  thực (thành công/hủy) không quan trọng, chỉ đọc lại trạng thái.

## Framework chỉ có Swift (chờ quyết định hướng cầu Swift)

AlarmKit, WorkoutKit (`WorkoutScheduler`), FinanceKit, FamilyControls, Messages (critical messaging, theo người nhận),
TrustInsights (iOS 27, theo context), WiFiInfrastructure (iOS 27, network sharing). MusicKit dùng chung quyền TCC
"Media & Apple Music" với `MediaLibraryPermission`, không cần module riêng. Spike `swiftPMDependencies` +
`localSwiftPackage` (AlarmKit) build, link và chạy được trên simulator; nhưng metadata publish ghi đường dẫn tuyệt đối
tới package local, nên bản publish phải trỏ tới package Swift từ xa (URL git + tag).

### Quyết định (người dùng chọn "Làm theo SwiftPM import")

- Một `Package.swift` ở **gốc repo** (swift-tools 6.0, `platforms: [.iOS(.v15)]`), mỗi framework một product/target
  `KmpPermission<Name>Bridge` với `path: "permission-<name>/swift"`. Lớp Swift `@objc(KP<Name>Bridge) public final class
  … : NSObject` chỉ phơi kiểu ObjC (Int raw, callback `(Int) -> Void`), gói `#available`/`#if canImport`.
- Mỗi module: `swiftPMDependencies { … }` — mặc định `localSwiftPackage(directory = rootProject.layout.projectDirectory,
  products = listOf("KmpPermission<Name>Bridge"))`; khi có Gradle property `kmpPermission.swiftPackageUrl` (lúc publish)
  thì `swiftPackage(url = url(<property>), version = exact(<project.version>), products =
  listOf(product("KmpPermission<Name>Bridge")))`. Tag phát hành `v<version>` đã là quy ước của repo.
- Kotlin import binding từ `swiftPMImport.dev.lowtide.permission.permission.<name>` (đã kiểm bằng spike).
- README: app dùng một trong các module này chạy một lần
  `XCODEPROJ_PATH=… ./gradlew :<module>:integrateLinkagePackage` và commit phần Xcode project thay đổi.

### Quyết định sau (2026-12-11): nhúng binary vào klib, bỏ SwiftPM import

Người dùng chọn cách của RevenueCat KMP SDK 3 ([bài viết](https://www.revenuecat.com/blog/engineering/kmp-swift-gradle)),
thay thế phần trên. Lý do: app dùng thư viện không phải chạy `integrateLinkagePackage`, không dính tính năng Alpha, publish
không cần URL git hay tag.

- Mỗi module một Swift package riêng ở `permission-<name>/swift` (`Package.swift` + `Sources/KmpPermission<Name>Bridge/`),
  mở được độc lập trong Xcode; bỏ `Package.swift` ở gốc repo.
- Convention plugin `kmp-permission.swift-bridge` (`build-logic/`), khai báo `swiftBridge { moduleName; packageName;
  weakFrameworks }`. Mỗi target iOS: `swiftc -emit-library -static -emit-objc-header` (gọi thẳng `swiftc`, vì `swift build`
  của Xcode 27 bỏ qua `--triple` iOS) → `.def` có `staticLibraries`, `linkerOpts = -L/usr/lib/swift -L<toolchain>/lib/swift/<sdk>
  -weak_framework …` và dòng hash của `.a` + header (để cinterop chạy lại, tránh klib giữ `.a` cũ) → cinterop `swiftBridge`.
- Binding Kotlin ở `dev.lowtide.permission.<name>.bridge`; cần `kotlin.mpp.enableCInteropCommonization=true` để `iosMain` thấy.
- Weak link: với Kotlin framework static, Xcode link cuối nên `linkerOpts` không áp dụng; Swift tự autolink framework và đánh
  dấu weak các symbol mới hơn iOS 15, ld chuyển framework đó thành `LC_LOAD_WEAK_DYLIB` (đã kiểm trên sample: AlarmKit,
  FinanceKit, WorkoutKit, TrustInsights weak; FamilyControls có từ iOS 15 nên strong).
- Sample `iosApp.xcodeproj` tham chiếu 6 package làm local package (không link vào target) để sửa Swift trong Xcode.

| Module | Object | iOS (Swift) | Android |
|---|---|---|---|
| `permission-alarm` | `AlarmPermission` | iOS 26+ `AlarmManager.shared.authorizationState` / `requestAuthorization()`; key `NSAlarmKitUsageDescription`; < 26 Unavailable | Granted (không có quyền runtime; exact alarm là special access ngoài thư viện, KDoc ghi) |
| `permission-workout` | `WorkoutSchedulerPermission` | `WorkoutScheduler.shared.authorizationState` / `requestAuthorization()` (iOS 17+) | Unavailable |
| `permission-finance` | `FinanceKitPermission` | iOS 17.4+ `FinanceStore.shared.authorizationStatus()` / `requestAuthorization()`; entitlement `com.apple.developer.financekit`, key `NSFinancialDataUsageDescription` | Unavailable |
| `permission-screen-time` | `ScreenTimePermission(member: ScreenTimeMember)` (`Individual`, `Child`) | iOS 16+ `AuthorizationCenter.shared.authorizationStatus` / `requestAuthorization(for:)`; entitlement `com.apple.developer.family-controls` | Unavailable |
| `permission-critical-messaging` | `CriticalMessagingPermission(recipients)` | theo API thật trong `Messages.swiftinterface` (`checkAuthorizationStatus(for:)` / `requestAuthorization(for:)`): Granted khi mọi người nhận authorized, Limited… không có lý do phù hợp → PermanentlyDenied nếu có người bị từ chối | Unavailable |
| `permission-trust-insights` | theo API thật (`InsightEvaluator.authorizationStatus(for:)` / `requestAuthorization(for:)`), iOS 27+ | Unavailable |
| `permission-wifi-sharing` | `WifiNetworkSharingPermission` | iOS 27+ `WINetworkSharingController` `authorizationState` / `requestAuthorization()` (`undetermined/denied/approved`) | Unavailable |

Người làm đọc `.swiftinterface` thật trong SDK để lấy tên chính xác; chỗ nào API cần tham số mà bảng chưa ghi thì chọn
tham số tối thiểu và ghi vào KDoc.
