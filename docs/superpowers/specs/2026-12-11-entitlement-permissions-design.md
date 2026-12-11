# Quyền cần entitlement: Siri, HomeKit, Focus, Health

Ngày: 2026-12-11. Người dùng: "thư viện này mục đích là cover việc xin quyền cho user chứ còn việc khai báo thêm là
của dev" → "làm luôn đi, cả HealthKit nữa". Spec trước (`2026-12-11-more-permissions-design.md`) loại bốn quyền này vì
cần entitlement; quyết định đó bị thay: bật capability là việc của app, giống khai `Info.plist` và manifest. Mỗi module
ghi rõ trong KDoc entitlement, key `Info.plist` và khai báo manifest cần có.

## Mục tiêu

- Bốn module mới: `permission-siri`, `permission-homekit`, `permission-focus`, `permission-health`.
- Cùng `PermissionController`, cùng bảy `PermissionStatus`, không bao giờ treo, không prompt khi chỉ đọc trạng thái.
- Không làm: `statusFlow`; Health Connect trên Android ≤ 33 (bản APK riêng, cần thư viện `connect-client`);
  quyền nền của Health (`READ_HEALTH_DATA_IN_BACKGROUND`, `READ_HEALTH_DATA_HISTORY`); kiểm entitlement lúc chạy (iOS
  không có API công khai đọc entitlement của chính app).

## Siri — `SiriPermission` (object)

- iOS: `INPreferences.siriAuthorizationStatus()`; `requestSiriAuthorization`. `notDetermined` → NotDetermined,
  `restricted` → Restricted, `denied` → PermanentlyDenied, `authorized` → Granted, giá trị lạ → PermanentlyDenied + NSLog.
  Key `NSSiriUsageDescription`. Entitlement `com.apple.developer.siri` (capability Siri).
- Android: `Unavailable` (không có quyền runtime tương ứng).

## Focus — `FocusStatusPermission` (object)

- iOS 15+: `INFocusStatusCenter.defaultCenter.authorizationStatus`; `requestAuthorizationWithCompletionHandler`. Ánh xạ
  như Siri. Dưới iOS 15 → Unavailable (kiểm bằng `NSProcessInfo.isOperatingSystemAtLeastVersion`). Key
  `NSFocusStatusUsageDescription`. Entitlement `com.apple.developer.usernotifications.communication` (capability
  Communication Notifications).
- Android: `Unavailable`.

## HomeKit — `HomeKitPermission` (object)

Tạo `HMHomeManager` là hiện prompt (Apple: "typically when you create a HMHomeManager instance"), nên `status()` không
được tạo manager khi chưa từng hỏi.

- Cờ `NSUserDefaults` key `dev.lowtide.permission.homekit.asked`, đặt `true` ngay trước khi `prompt()` tạo manager.
- `status()`: cờ chưa đặt → NotDetermined, không đụng HomeKit. Cờ đã đặt → tạo (hoặc dùng lại) một `HMHomeManager` giữ
  trong handler cùng delegate giữ mạnh; nếu `authorizationStatus` chưa có bit `determined`, chờ
  `homeManager:didUpdateAuthorizationStatus:` hoặc `homeManagerDidUpdateHomes:` tối đa 2 s rồi đọc lại.
- Ánh xạ bitmask: có `authorized` → Granted; có `restricted` → Restricted; có `determined` không `authorized` →
  PermanentlyDenied; không có `determined` → NotDetermined.
- `prompt()`: đặt cờ, tạo manager, chờ callback delegate ở trên (không timeout khi chưa determined: prompt đang hiện,
  người dùng chưa trả lời; nhưng nếu manager báo update mà vẫn không determined thì trả về).
- Hệ quả ghi trong KDoc: app tự tạo `HMHomeManager` ở chỗ khác trước khi gọi thư viện sẽ đọc NotDetermined cho tới lần
  `request()` đầu (lần đó không hiện gì, trạng thái đúng ngay sau).
- Key `NSHomeKitUsageDescription`. Entitlement `com.apple.developer.homekit`.
- Android: `Unavailable`.

## Health — `HealthPermission(read, write)` (class) + `HealthDataType` (enum)

Một quyền Health là một tập loại dữ liệu, nên đây là `public class HealthPermission(read: Set<HealthDataType>,
write: Set<HealthDataType> = emptySet())`, equals/hashCode theo hai tập (giữ `@Stable` của `Permission`: bất biến).
Cả hai rỗng → `IllegalArgumentException` ở constructor. App giữ instance trong một `val` rồi dùng lại.

`HealthDataType` (16 giá trị, có trên cả hai nền tảng):

| Enum | iOS (HealthKit) | Android (`android.permission.health.READ_/WRITE_…`) |
|---|---|---|
| `Steps` | `HKQuantityTypeIdentifierStepCount` | `STEPS` |
| `HeartRate` | `…HeartRate` | `HEART_RATE` |
| `RestingHeartRate` | `…RestingHeartRate` | `RESTING_HEART_RATE` |
| `ActiveEnergyBurned` | `…ActiveEnergyBurned` | `ACTIVE_CALORIES_BURNED` |
| `Distance` | `…DistanceWalkingRunning` | `DISTANCE` |
| `Weight` | `…BodyMass` | `WEIGHT` |
| `Height` | `…Height` | `HEIGHT` |
| `BodyFat` | `…BodyFatPercentage` | `BODY_FAT` |
| `Sleep` | category `HKCategoryTypeIdentifierSleepAnalysis` | `SLEEP` |
| `BloodPressure` | `…BloodPressureSystolic` + `…BloodPressureDiastolic` (correlation type không xin quyền được) | `BLOOD_PRESSURE` |
| `BloodGlucose` | `…BloodGlucose` | `BLOOD_GLUCOSE` |
| `OxygenSaturation` | `…OxygenSaturation` | `OXYGEN_SATURATION` |
| `BodyTemperature` | `…BodyTemperature` | `BODY_TEMPERATURE` |
| `RespiratoryRate` | `…RespiratoryRate` | `RESPIRATORY_RATE` |
| `Exercise` | `HKObjectType.workoutType()` | `EXERCISE` |
| `Hydration` | `…DietaryWater` | `HYDRATION` |

`LimitedReason` thêm `PartialHealthData` ("Health: một phần loại dữ liệu được cấp").

### iOS

- `HKHealthStore.isHealthDataAvailable()` false → Unavailable.
- `getRequestStatusForAuthorizationToShare(write, read)`: `shouldRequest` → NotDetermined; `unknown` hoặc lỗi →
  NotDetermined + NSLog; `unnecessary` →
  - `write` rỗng → Granted. Apple giấu việc từ chối quyền đọc (đọc ra như không có dữ liệu); KDoc ghi rõ.
  - Đếm loại ghi có `HKAuthorizationStatusSharingAuthorized`: tất cả → Granted; không loại nào → PermanentlyDenied;
    một phần → Limited(PartialHealthData).
- `prompt()`: `requestAuthorizationToShareTypes(write, read)`; completion (hàng đợi bất kỳ) resume một lần.
- Key: `NSHealthShareUsageDescription` khi `read` không rỗng, `NSHealthUpdateUsageDescription` khi `write` không rỗng.
  Entitlement `com.apple.developer.healthkit`.
- Hàm thuần `healthStatusOf(requestStatus, writeStatuses)` để test không cần `HKHealthStore`.

### Android

- API ≥ 34: quyền Health Connect là quyền framework, đi qua `requestPermissions` như mọi quyền khác (đã đo trên API 37
  với `READ_HEART_RATE`). `requestedPermissions` = `READ_x` cho mỗi loại đọc + `WRITE_x` cho mỗi loại ghi, thứ tự ổn
  định; mọi quyền đều bắt buộc khai manifest.
- API ≤ 33 → Unavailable (`isAvailable`).
- `grantedStatus`: tất cả granted → Granted; một phần → Limited(PartialHealthData); không có → null.
- `flagKey` = `"health:" +` danh sách quyền đã sort nối bằng `,` (ổn định cho cùng tập).
- KDoc ghi activity-alias `VIEW_PERMISSION_USAGE` + `HEALTH_PERMISSIONS` (đã có trong sample) là bắt buộc.

## Sample, tài liệu, test

- Sample: thêm bốn dòng (Health dùng `HealthPermission(read = setOf(Steps, HeartRate), write = setOf(Steps))`); iOS
  `Info.plist` thêm năm key; `iosApp.entitlements` với bốn entitlement, nối vào target qua `CODE_SIGN_ENTITLEMENTS`;
  Android manifest thêm `READ_STEPS`, `WRITE_STEPS` (`READ_HEART_RATE` đã có).
- README: bảng thêm bốn dòng, cột "khai báo" ghi entitlement.
- Test: iOS — hàm ánh xạ của Siri, Focus, HomeKit (bitmask), Health (`healthStatusOf`). Android — Siri/Focus/HomeKit
  Unavailable; Health: danh sách quyền, `flagKey` ổn định với thứ tự tập khác nhau, Unavailable dưới 34, constructor
  rỗng ném lỗi, equals theo giá trị.
