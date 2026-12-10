# Android: lấy Activity và launcher cho request

Ngày: 2026-12-10. Nền: `docs/research/reports/Khảo sát quyền Android iOS KMP.md` (mục "Check, request và đường đi của kết quả"),
`docs/research/research_notes/Khảo sát quyền Android iOS KMP/android_request_mechanics.md`.

## Mục đích

Xin quyền trên Android bắt buộc phải có một `ComponentActivity` (để có `activityResultRegistry`). `permission-core` hứa không
cần Compose, nên core phải tự có Activity mà app không phải truyền vào (moko bắt `bind(activity)` và chờ 2 giây rồi ném lỗi nếu
quên — đó là thứ cần tránh). Thiết kế này là hạ tầng: tìm Activity, mở hộp thoại, nhận kết quả. Suy trạng thái
(`PermanentlyDenied`, cờ "đã hỏi") và định danh quyền là hai thiết kế kế tiếp, dùng hạ tầng này.

- Mục tiêu: `request()` gọi được từ bất cứ đâu (ViewModel, code không Compose); một đường launcher duy nhất cho cả core và Compose; kết quả không mất khi xoay màn hình.
- Không làm: sống sót qua process death (coroutine của process cũ không cứu được; trạng thái được đọc lại khi app resume là đủ).
- Phản mục tiêu: hộp thoại hệ thống bật lên khi người dùng không còn ở ngữ cảnh đã yêu cầu; request treo vô hạn khoá mọi request sau.

## Các hướng đã cân nhắc

- **A. Core tự theo dõi Activity qua `ActivityLifecycleCallbacks` + `activityResultRegistry.register(key, …)` không gắn lifecycle** — người dùng chọn. Không cần Compose, không cần `bind`.
- B. Activity trong suốt riêng (Grant, Kaluga): bền nhất với process death nhưng có chuyển cảnh, tự lo theme/animation/task flags, thêm Activity vào manifest thư viện. Không chọn vì process death đã chấp nhận là best-effort.
- C. Chỉ qua Compose (`rememberLauncherForActivityResult`): phá lời hứa core không Compose, ViewModel không request được. Loại.

## Thiết kế

**Khởi tạo (theo kmp-ads).** App gọi `PermissionsAndroid.install(application)` trong `Application.onCreate()`; gọi muộn hơn thì bộ
theo dõi bỏ sót Activity đã start. Gọi lần hai trả về cùng một instance. Không dùng androidx.startup. `install` trả về
`PermissionController` khi controller Android có (thiết kế suy trạng thái); trong phạm vi này nó chỉ dựng hạ tầng.

**Theo dõi Activity.** `ActivityTracker` (internal) đăng ký `ActivityLifecycleCallbacks`, giữ bằng tham chiếu yếu các Activity
đang **started** (đang hiển thị), Activity start gần nhất đứng đầu. Dùng started, không đòi resumed: launcher mở được hộp thoại từ
started, và multi-window / Activity trong suốt phía trên không làm request hỏng.

**Không có Activity foreground.** `request()` chờ tối đa **1 giây** cho một Activity start (che khoảnh khắc chuyển A → B, đóng
Activity trong suốt). Hết hạn: không hiện prompt, trả trạng thái hiện tại, ghi `Log.w` (tag `kmp-permission`) nói request bị bỏ qua.
Activity đứng đầu không phải `ComponentActivity`: ném `IllegalStateException` (lỗi cấu hình của app, cùng tinh thần với thiếu khai báo manifest).

**Launcher.** `PermissionRequester` (internal):

- Một `Mutex` cho mọi request; mỗi lúc một hộp thoại.
- `activity.activityResultRegistry.register(KEY, RequestMultiplePermissions(), callback)` — bản không nhận `LifecycleOwner`, nên gọi được cả khi Activity đã STARTED. `KEY` cố định (`dev.lowtide.permission.request`); dùng một key là đủ vì Mutex.
- Xoay màn hình: Activity cũ bị destroy với `isChangingConfigurations == true`; registry của Activity mới khôi phục key đang chờ. Khi Activity mới được tạo trong lúc còn request chờ, requester đăng ký lại đúng `KEY` trên registry mới và nhận kết quả.
- Activity bị destroy hẳn (`isFinishing`, không phải đổi cấu hình) khi còn chờ: huỷ chờ, trả trạng thái đọc lại.
- Kết quả rỗng (request bị hệ thống huỷ, hoặc chồng request) coi như người dùng đóng hộp thoại: trả trạng thái đọc lại.
- Luôn `unregister()` sau khi có kết quả hoặc bị huỷ; coroutine bị huỷ thì cũng unregister (hộp thoại hệ thống không đóng được, kết quả về sau bị bỏ).

**`status()`** chỉ cần `applicationContext` (`ContextCompat.checkSelfPermission`), không cần Activity. Riêng `shouldShowRequestPermissionRationale`
cần Activity; requester cho thiết kế suy trạng thái mượn Activity started hiện tại.

**Compose.** `permission-ui-compose` không có launcher riêng; nó chỉ cung cấp controller của core qua `LocalPermissionController`.
Logic suy trạng thái nhờ vậy chỉ nằm một chỗ.

**Dependency.** `permission-core` `androidMain`: `androidx.activity:activity` (bản thường, không phải `activity-compose`), cùng phiên bản
`androidx-activity` mà catalog đang có cho sample (1.13.0).

## Kiểm thử

Robolectric (`@Config(sdk = [35])`) trong `permission-core/androidHostTest`, theo quy ước repo:

- Requester nhận registry qua một `ActivityResultRegistryOwner` để test thay bằng registry giả trả kết quả định sẵn.
- Không có Activity started → hết 1 giây trả trạng thái, không launch.
- Activity start trong khoảng chờ → launch trên Activity đó.
- Hai request đồng thời → chạy lần lượt (Mutex).
- Xoay màn hình (`ActivityController.recreate()`) giữa chừng → kết quả vẫn về.
- Activity finish giữa chừng → trả trạng thái, unregister.
- Activity không phải `ComponentActivity` → `IllegalStateException`.

## Để lại cho người làm (quyết định của mình, có thể sửa)

- Tên `PermissionsAndroid`, `ActivityTracker`, `PermissionRequester`, `KEY`, tag log.
- Log bằng `android.util.Log`, chưa có interface logger tiêm vào (kmp-ads có `AdLogger`; thêm khi cần).
- Thời gian chờ 1 giây là hằng nội bộ, chưa cấu hình được.
- Sample `androidApp` thêm `Application` gọi `install` khi controller Android có; trước đó sample vẫn dùng `FakePermissionController`.
