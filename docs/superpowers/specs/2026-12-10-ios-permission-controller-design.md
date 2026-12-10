# iOS PermissionController

Ngày: 2026-12-10. Nền: `docs/research/reports/Khảo sát quyền Android iOS KMP.md` (mục iOS: bảng quyền, "Biến callback
thành suspend", "Bẫy delegate", "Info.plist, ITMS-90683", "Settings, SIGKILL", "Test trên iOS"), thiết kế Android
`2026-12-10-android-permission-controller-design.md` (đã làm: `Permission` là interface, mỗi quyền một module, iOS chỉ có
handler rỗng).

Người dùng giao việc bằng một mục tiêu ("làm iOS, làm thật tốt") và không duyệt từng bước, nên mọi lựa chọn dưới đây là
**quyết định của người thiết kế**, ghi rõ lý do để duyệt lại sau.

## Mục đích

Có `PermissionController` thật trên iOS cho bốn quyền v1 (camera, microphone, notifications, location foreground), cùng
bảy `PermissionStatus` như Android, để sample và app dùng thư viện chạy một API trên cả hai nền tảng.

- Mục tiêu: `status()` đọc đúng trạng thái framework; `request()` hiện prompt hệ thống, chờ người dùng trả lời rồi trả
  trạng thái đọc lại; thiếu purpose string trong Info.plist thì ném lỗi rõ ràng thay vì để TCC giết app; mỗi app chỉ link
  framework của quyền nó dùng (giữ nguyên lý do tách module).
- Không làm: location Always, nâng độ chính xác tạm thời (`requestTemporaryFullAccuracyAuthorization`), tuỳ chọn
  notification (provisional, critical), `statusFlow`, các quyền ngoài bốn quyền v1.
- Phản mục tiêu: `request()` treo vĩnh viễn (moko #177, #129; Flutter #1457); crash "Already resumed" khi callback gọi hai
  lần; crash vì enum mới của Apple; core tham chiếu một framework quyền nào đó (ITMS-90683).

## Các hướng đã cân nhắc

**Ai làm phần việc theo framework.** (a) controller có `when` theo quyền: core phải import AVFoundation, CoreLocation…,
đúng cái bẫy ITMS-90683. **(b) Handler iOS của từng module tự đọc và tự hiện prompt, controller chỉ điều phối** — chọn:
giống Android, core không import framework quyền nào ngoài UIKit/Foundation.

**Giao diện handler: hành vi hay dữ liệu.** Android handler trả dữ liệu (danh sách quyền, cờ) vì mọi quyền dùng chung một
cơ chế. iOS mỗi framework một cơ chế (completion handler, delegate, notification settings async), nên handler iOS là
**hành vi**: `status()` và `prompt()` suspend; controller giữ phần chung (kiểm Info.plist, tuần tự hoá, chạy trên main,
đọc lại sau prompt).

**Khi nào hiện prompt.** (a) Luôn gọi API request như Android: camera/mic/notification trả ngay đáp án đã lưu, nhưng
`requestWhenInUseAuthorization` là no-op **không callback** khi đã quyết, nên chờ là treo. **(b) Handler nói trạng thái
nào còn hiện được prompt** (`canPrompt`, mặc định chỉ `NotDetermined`) — chọn. Notification ghi đè: từ provisional vẫn
xin được quyền đầy đủ bằng prompt.

**Thiếu Info.plist key: ném hay trả trạng thái.** Giữ đúng hợp đồng đã ghi ở `PermissionController.request`: ném
`IllegalStateException` nêu tên key. Đây là lỗi lập trình, phải lộ ra ở lần chạy debug đầu tiên.

**Lối vào public.** Android cần `install(application)` vì phải đăng ký callback Activity. iOS không cần gì để cài, nên
chỉ có `PermissionsIos.controller` (một instance cho process). Không dùng `expect`/`actual` cho lối vào chung vì hai nền
tảng khác chữ ký (Android cần `Application`).

## Thiết kế

### Móc iOS (permission-core, iosMain, `@PermissionModuleApi`)

```kotlin
public interface IosPermissionHandler : PermissionHandler {
    public val usageDescriptionKeys: List<String>          // key Info.plist bắt buộc trước khi request
    public suspend fun status(): PermissionStatus           // gọi trên main
    public fun canPrompt(current: PermissionStatus): Boolean = current == PermissionStatus.NotDetermined
    public suspend fun prompt()                             // gọi trên main, trả về khi prompt đã đóng
}
```

Hợp đồng `prompt()`: trả về đúng một lần khi người dùng đã trả lời, hoặc khi biết chắc prompt không hiện; huỷ coroutine
chỉ tháo người chờ (prompt hệ thống vẫn hiện, câu trả lời vẫn được lưu, lần `status()` sau sẽ thấy). Kết quả của prompt
(Bool) bị bỏ qua: controller luôn đọc lại `status()`, vì `granted == false` của notification gộp cả "denied" và "lỗi".

### Controller (permission-core, iosMain, internal)

```kotlin
internal class IosPermissionController(
    private val infoPlist: InfoPlist = InfoPlist.MainBundle,      // fun interface: has(key)
    private val settings: SettingsOpener = SettingsOpener.System, // fun interface: open()
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : PermissionController
```

- `status(p)`: `withContext(main) { handler.status() }`.
- `request(p)`: kiểm mọi `usageDescriptionKeys` trước (thiếu → ném, chưa chạm framework); rồi trong một `Mutex` chung:
  `before = status`; `canPrompt(before)` sai → trả `before`; đúng → `prompt()` rồi trả `status()` đọc lại. Mutex vì iOS
  chỉ hiện một alert mỗi lúc.
- `openAppSettings()`: mở `UIApplicationOpenSettingsURLString` bằng `openURL(url, options = emptyMap(), completionHandler
  = null)` ba tham số trên main queue (bản một tham số không còn chạy từ iOS 18); không dùng `canOpenURL` (deprecated 27).
- Handler không phải `IosPermissionHandler` → `IllegalStateException` như Android.
- `mainDispatcher` inject được vì trong `iosSimulatorArm64Test` test chạy trên main thread: `Dispatchers.Main` ở đó sẽ
  deadlock.

`public object PermissionsIos { public val controller: PermissionController }`: tạo lười một `IosPermissionController`.

### Bốn handler (mỗi module, iosMain)

Mỗi handler tách hàm map thuần (`internal fun xxxStatusOf(raw): PermissionStatus`) để test không cần framework. Giá trị
lạ (Apple thêm case sau) → `PermanentlyDenied` và `NSLog` một dòng `kmp-permission: …`: không giả là được cấp, vẫn có
đường Settings.

| Quyền | `status()` | `prompt()` | Key | Ghi chú |
|---|---|---|---|---|
| Camera | `AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)`: notDetermined → `NotDetermined`, restricted → `Restricted`, denied → `PermanentlyDenied`, authorized → `Granted` | `requestAccessForMediaType(AVMediaTypeVideo)`, resume ở completion | `NSCameraUsageDescription` | Không báo `Unavailable`: mọi máy iOS 18.2+ có camera, còn simulator vẫn hiện được prompt |
| Microphone | `AVAudioApplication.sharedInstance.recordPermission`: undetermined → `NotDetermined`, denied → `PermanentlyDenied`, granted → `Granted` | `AVAudioApplication.requestRecordPermissionWithCompletionHandler` | `NSMicrophoneUsageDescription` | API iOS 17 không có `restricted` |
| Notifications | `getNotificationSettingsWithCompletionHandler` → `authorizationStatus`: notDetermined, denied → `PermanentlyDenied`, authorized → `Granted`, provisional/ephemeral → `Limited(ProvisionalNotifications)` | `requestAuthorizationWithOptions(alert or badge or sound)` | không có | `canPrompt` thêm `Limited(ProvisionalNotifications)` |
| Location | `CLLocationManager.authorizationStatus` + `accuracyAuthorization`: notDetermined, restricted, denied → `PermanentlyDenied`, whenInUse/always + reduced → `Limited(ApproximateLocation)`, còn lại → `Granted` | `requestWhenInUseAuthorization` + chờ (dưới) | `NSLocationWhenInUseUsageDescription` | `denied` gồm cả tắt Location Services toàn máy: vẫn là đường Settings |

Camera, mic, notification: callback có thể đến trên queue bất kỳ, bọc bằng `suspendCancellableCoroutine` (resume từ thread
khác an toàn với memory manager hiện tại; `CancellableContinuation` bỏ qua resume sau khi đã huỷ).

`CLAccuracyAuthorization` được Kotlin/Native import thành enum Kotlin (các status khác là hằng `Long`/`Int`), nên một giá
trị lạ sẽ ném ngay ở ranh giới interop: đọc nó trong `runCatching`, lỗi thì coi là độ chính xác đầy đủ và log.

### Chờ prompt location

Location không có completion và chỉ báo khi trạng thái **đổi**. Handler giữ một `CLLocationManager` và delegate sống suốt
process (tạo lười trên main; delegate giữ bằng tham chiếu mạnh vì `delegate` là weak). Lúc tạo manager, delegate được gọi
một lần: bỏ qua vì chưa có ai chờ.

Phần quyết định khi nào xong tách thành một lớp thuần `PromptWaiter` để test bằng sự kiện giả:

- trước khi gọi: app không `active` → prompt sẽ không hiện, trả ngay (không gọi API);
- vũ trang người chờ, rồi gọi `requestWhenInUseAuthorization()`;
- xong khi: delegate báo trạng thái khác `notDetermined` (trả lời prompt nào cũng đổi trạng thái); **hoặc** app nhận
  `didBecomeActive` sau một `willResignActive` trong lúc chờ (app bị đưa xuống nền khi prompt còn đó);
- **không có thời hạn "prompt không hiện".** Bản thiết kế đầu có hạn 3 giây nếu chưa thấy `willResignActive`; thử trên
  simulator iOS 27.2 cho thấy alert location **không** làm app resign, nên hạn đó trả `NotDetermined` khi prompt còn
  trên màn hình. Các trường hợp prompt không hiện đã bị chặn trước khi gọi (app không active, trạng thái khác
  `notDetermined`, thiếu key Info.plist); người gọi vẫn huỷ được;
- xong rồi thì gỡ observer và người chờ; các sự kiện đến sau bị bỏ qua (không bao giờ resume hai lần).

### Test (iosSimulatorArm64Test)

- core `iosTest`: controller với handler giả và `InfoPlist` giả, `mainDispatcher` là dispatcher của `runTest`: status đi
  qua handler; request bỏ prompt khi `canPrompt` sai; request gọi prompt rồi đọc lại; thiếu key thì ném trước khi chạm
  handler (nêu tên key); hai request đồng thời chạy lần lượt; huỷ một request đang chờ thì request sau vẫn chạy; handler
  không phải iOS thì ném.
- mỗi module `iosTest`: bảng map raw → trạng thái, kể cả giá trị lạ; `canPrompt` của notification.
- location `iosTest`: `PromptWaiter` — xong khi trạng thái đổi; bỏ qua callback `notDetermined`; xong khi active lại sau
  resign; vẫn chờ khi không có sự kiện nào (người dùng đang đọc prompt); không xong hai lần.

Prompt thật không test được trong unit test (không ai bấm); kiểm bằng sample trên simulator.

### Sample

`MainViewController` dùng `PermissionsIos.controller` thay cho fake. `Info.plist` của iosApp thêm ba purpose string
(camera, micro, location when-in-use). `FakePermissionController` vẫn giữ làm ví dụ test/preview.

### Privacy manifest

Không cần: phía iOS không dùng `UserDefaults` hay các API "required reason" (iOS tự có `notDetermined`, không cần cờ "đã
hỏi").

## Để lại cho người làm

Tên các type internal, thông điệp lỗi, cách tổ chức file trong từng module.
