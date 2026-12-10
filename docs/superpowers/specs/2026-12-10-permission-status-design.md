# PermissionStatus: mô hình trạng thái

Ngày: 2026-12-10. Nền: `docs/research/reports/Khảo sát quyền Android iOS KMP.md`.

## Mục đích

`PermissionStatus` là kiểu mà adapter Android/iOS, UI Compose và test cùng dựa vào. Dưới `explicitApi()`
nó là API công khai, sửa sau là breaking change, nên chốt trước khi viết code nền tảng. Skeleton hiện có
4 giá trị (`NotDetermined, Granted, Denied, DeniedPermanently`), không chứa được limited, restricted hay
"máy không có", là những trạng thái các thư viện khác đã gộp sai và gây bug (moko #132/#153/#191, Calf #191).

- Mục tiêu: mỗi trạng thái ứng với đúng một vai trò UI (14 tình huống trong báo cáo); một `when` dùng được cho mọi quyền.
- Không làm: chi tiết có kiểu riêng theo từng quyền (precision/scope location) — để sau, thành API riêng nếu cần.
- Phản mục tiêu: một trạng thái mang hai nghĩa (như `Denied(false)` của Calf/Accompanist, hay `NotApplicable` vừa "không cần" vừa "không có").

## Các hướng đã cân nhắc

- **A. Một kiểu chung 7 trạng thái, chi tiết trong `Limited(reason)`** — người dùng chọn. UI gate chọn màn chỉ từ trạng thái; mở rộng sau bằng API riêng cho location mà không phá kiểu chung.
- B. Hai tầng: trạng thái chung + chi tiết có kiểu theo quyền (`Permission<LocationDetail>`). Chính xác hơn nhưng generic lan khắp API; không chọn.
- Trong A, từ chối là hai trạng thái (`Denied` + `PermanentlyDenied`) thay vì `Denied(canAskAgain)`: `when` gọn hơn.

## Thiết kế

```kotlin
public sealed interface PermissionStatus {
    public data object NotDetermined : PermissionStatus
    public data object Granted : PermissionStatus
    public data class Limited(val reason: LimitedReason) : PermissionStatus
    public data object Denied : PermissionStatus
    public data object PermanentlyDenied : PermissionStatus
    public data object Restricted : PermissionStatus
    public data object Unavailable : PermissionStatus
}
```

| Trạng thái | Nghĩa | Android | iOS | Vai trò UI |
|---|---|---|---|---|
| `NotDetermined` | Chưa hỏi; prompt hệ thống còn hiện | Chưa cấp, rationale `false`, chưa từng request (cờ lưu bền); dismiss lần đầu | `notDetermined`; "Allow Once" hết hạn | Primer (tuỳ chọn) |
| `Granted` | App truy cập được | `checkSelfPermission` granted; OS không gate quyền này (ví dụ `ACCESS_LOCAL_NETWORK` khi target < 37); notification < 33 qua `areNotificationsEnabled()` | `authorized`, `fullAccess`, `authorizedAlways`… | Nội dung |
| `Limited(reason)` | Truy cập một phần, có đường nâng cấp | Chỉ COARSE; chỉ `READ_MEDIA_VISUAL_USER_SELECTED`; có foreground thiếu background | `limited`, `writeOnly`, `provisional`/`ephemeral`, `reducedAccuracy`, When-In-Use khi cần Always | "Quản lý lựa chọn" / "Nâng cấp" |
| `Denied` | Đã từ chối, hỏi lại được | Rationale `true` (`USER_SET`) | ATT ở EU sau một năm | Rationale |
| `PermanentlyDenied` | Chỉ còn Settings | Suy ra: chưa cấp, rationale `false`, đã từng request, kiểm trước/sau | `denied` | Thông báo inline + "Mở Settings" |
| `Restricted` | Bị phụ huynh/MDM chặn, Settings không giúp | Không bao giờ phát ra (không phân biệt được qua API public) | `restricted` | Giải thích, không nút Settings |
| `Unavailable` | Máy/OS không có hoặc không đọc được | Phần cứng không có; quyền không tồn tại ở `SDK_INT` hiện tại mà cũng không có đường thay thế | Không có API trạng thái (Local Network, Nearby Interaction) hoặc thiết bị không hỗ trợ | Ẩn tính năng |

`LimitedReason` (sealed interface): `ApproximateLocation`, `ForegroundLocationOnly`, `SelectedPhotos`,
`SelectedContacts`, `WriteOnlyCalendar`, `ProvisionalNotifications`.

Quy tắc kèm theo:

- `request()` trả `PermissionStatus` (đọc lại sau khi hộp thoại đóng); dismiss → `NotDetermined`. Không có kiểu `Cancelled`.
- Thiếu khai báo manifest / key Info.plist: `request()` ném exception (lỗi lập trình), không phải trạng thái.
- Android `PermanentlyDenied` là suy luận; KDoc ghi rõ có thể sai (restore backup, đổi trong Settings). `Restricted` ghi rõ chỉ iOS.
- Quyền bị đổi tên theo API (Bluetooth < 31 gate bởi location) map sang quyền thay thế, không trả `Unavailable`.
- Enum/case lạ của iOS không bao giờ crash: map về trạng thái an toàn và log.

## Để lại cho người làm (quyết định của mình, có thể sửa)

- Tên `PermanentlyDenied` thay `DeniedPermanently` của skeleton; `isGranted` giữ, chỉ `Granted` là true. Có thể thêm `hasAccess` (`Granted` hoặc `Limited`) nếu UI cần.
- `LimitedReason` là sealed: thêm reason mới ở bản minor sẽ phá `when` đầy đủ của người dùng — KDoc khuyên có nhánh `else`.
- Sửa `FakePermissionController` của sample theo kiểu mới.

## Độ ổn định với Compose (người dùng chốt)

`PermissionStatus`, các case và `LimitedReason` gắn `@Immutable` từ `androidx.compose.runtime:runtime-annotation`
(1.13.0: chỉ 6 annotation, chỉ phụ thuộc `kotlin-stdlib`, có biến thể Android/iosArm64/iosSimulatorArm64).
Lý do: `compose-stability.conf` là tuỳ chọn compiler chỉ áp cho module khai báo nó, nên app dùng thư viện vẫn
thấy các kiểu này là unstable (`Limited(reason)` recompose mỗi lần đọc lại); annotation nằm trong class đã
publish nên mọi module dùng thư viện đều đọc được. `permission-core` vẫn không phụ thuộc Compose runtime hay
Compose compiler. Bỏ `permission-ui-compose/compose-stability.conf` và khối `composeCompiler { stabilityConfigurationFiles }`
ở `permission-ui-compose` và `sample/shared` (enum như `Permission` vốn được Compose coi là stable).
- Định danh quyền (`Permission` enum hay mỗi module tự định nghĩa) là quyết định riêng, chưa chốt ở đây.
