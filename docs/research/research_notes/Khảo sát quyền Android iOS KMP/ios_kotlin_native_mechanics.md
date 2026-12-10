# iOS permissions from Kotlin/Native: request/result mechanics, interop pitfalls and runtime behavior that shape a KMP permission library

Scope: the iOS side of `suspend fun request(permission): PermissionStatus`, `suspend fun status(permission)` and change observation, built in `iosMain` with Kotlin 2.x (project: Kotlin 2.5.0, CMP 1.13, iOS 18+). Sources were read on 2026-12-10. moko-permissions sources were read at `master` (latest release 0.20.1, 2025-08-28), and Calf sources at `main`, via the GitHub API. Local tool output comes from Xcode 27.2 (27B52) on this machine.

---

## 1. Turning completion-handler APIs into suspend functions: threading, memory model, cancellation

### Takeaway
Wrap each completion-handler API in `suspendCancellableCoroutine` and resume exactly once. Completion handlers may arrive on any queue. With the current Kotlin/Native memory manager, resuming a continuation from any thread is fine, but the request itself should be started on the main thread (`withContext(Dispatchers.Main)`), because several frameworks (Core Location, Core Bluetooth with a `nil` queue) deliver callbacks on the run loop or queue of the creating thread. Cancelling the coroutine cannot dismiss the system prompt, so cancellation should only detach the waiter. The underlying manager and delegate must stay alive until the system answers.

### Cited Findings
- `Dispatchers.Main` on Apple targets is `DarwinMainDispatcher`, which does `dispatch_async(dispatch_get_main_queue())` inside an `autoreleasepool`. `Dispatchers.Main.immediate` skips the dispatch when `CFRunLoopGetCurrent() == CFRunLoopGetMain()`. `Dispatchers.Default` is `dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT)` — [kotlinx.coroutines nativeDarwin/Dispatchers.kt](https://github.com/Kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/nativeDarwin/src/Dispatchers.kt)
- Apple's newer API declarations mark completion handlers `@Sendable` (for example `AVCaptureDevice.requestAccess(for:completionHandler: @escaping @Sendable (Bool) -> Void)`, `PHPhotoLibrary.requestAuthorization(for:handler: @Sendable ...)`, `UNUserNotificationCenter.requestAuthorization(options:completionHandler: @Sendable ...)`), which means they can be called off the main thread. Each also has an `async` overload — [AVCaptureDevice.requestAccess](https://developer.apple.com/documentation/avfoundation/avcapturedevice/requestaccess(for:completionhandler:)), [PHPhotoLibrary.requestAuthorization(for:handler:)](https://developer.apple.com/documentation/photos/phphotolibrary/requestauthorization(for:handler:)), [UNUserNotificationCenter.requestAuthorization](https://developer.apple.com/documentation/usernotifications/unusernotificationcenter/requestauthorization(options:completionhandler:))
- `UIApplication.open(_:options:completionHandler:)` declares its completion as `@MainActor @Sendable (Bool) -> Void`, so it runs on main — [UIApplication.open](https://developer.apple.com/documentation/uikit/uiapplication/open(_:options:completionhandler:))
- AVCaptureDevice.requestAccess: "Calling this method doesn't block the thread while the system is prompting the user for access." "The system saves the user's selection so that it doesn't have to prompt the user again." — [Apple docs](https://developer.apple.com/documentation/avfoundation/avcapturedevice/requestaccess(for:completionhandler:))
- UNUserNotificationCenter.requestAuthorization: "Subsequent calls to this method don't prompt the person again", and the completion handler runs "after determining the authorization status" — [Apple docs](https://developer.apple.com/documentation/usernotifications/unusernotificationcenter/requestauthorization(options:completionhandler:))
- When Kotlin suspend functions are called from Swift, "completion handlers might be called on threads other than the main one". The doc's example shows the handler running on a non-main `NSThread` — [Kotlin docs: Integration with Swift/Objective-C ARC](https://kotlinlang.org/docs/native-arc-integration.html)
- Swift/ObjC object deinitializers run "on the main thread if these objects are passed to Kotlin on the main thread". Otherwise they run on a special GC thread that has a run loop and drains autorelease pools. `kotlin.native.binary.objcDisposeOnMain=false` changes this — [Kotlin docs: ARC integration](https://kotlinlang.org/docs/native-arc-integration.html)
- Mixed Kotlin/ObjC retain cycles: "if at least one Objective-C object is present, the retain cycle of a whole graph of objects cannot be reclaimed, and it's impossible to break the cycle from the Kotlin side". The doc advises weak or unowned references — [Kotlin docs: ARC integration](https://kotlinlang.org/docs/native-arc-integration.html)
- Kotlin lambdas are converted to ObjC blocks. Exported `suspend` functions appear as completion handlers that always carry an `NSError*` — [Kotlin docs: Objective-C/Swift interop](https://kotlinlang.org/docs/native-objc-interop.html)
- moko-permissions hops to main before resuming: `mainContinuation { }` runs the block directly if `NSThread.isMainThread()`, otherwise through `MainRunDispatcher`, which calls `NSRunLoop.mainRunLoop.performBlock`. It uses `suspendCoroutine`, not the cancellable variant — [moko Async.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions/src/iosMain/kotlin/dev/icerock/moko/permissions/Async.kt), [MainRunDispatcher.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions/src/iosMain/kotlin/dev/icerock/moko/permissions/MainRunDispatcher.kt), [AVCaptureDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-avfoundation/src/iosMain/kotlin/dev/icerock/moko/permissions/avfoundation/AVCaptureDelegate.kt)
- Calf's iOS state object calls `permissionDelegate.getPermissionStatus { status -> scope.launch(Dispatchers.Main) { this.status = status } }`. It always marshals results to Main before writing Compose state — [Calf MutablePermissionState.ios.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/MutablePermissionState.ios.kt)

### Inferences
- Recommended shape (a sketch, not taken from a source):
  ```kotlin
  suspend fun requestCamera(): Boolean = withContext(Dispatchers.Main) {
      suspendCancellableCoroutine { cont ->
          AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
              // any queue; tryResume-style guard: resume at most once
              if (cont.isActive) cont.resume(granted)
          }
          // no invokeOnCancellation action possible: the prompt cannot be dismissed programmatically
      }
  }
  ```
  After resuming, re-read the status synchronously (for example `authorizationStatusForMediaType`) and map it to `PermissionStatus`. Do not trust the boolean alone: the notifications `granted` flag is false for both "denied" and "error".
- Since the new memory manager (no object freezing), resuming a `CancellableContinuation` from a background queue is safe. `withContext(Dispatchers.Main)` around the whole call returns the caller to main anyway. This is background knowledge about the K/N memory manager; the ARC page read above does not state it directly.
- Cancellation semantics to document: if the caller's scope is cancelled while the prompt is up, the coroutine ends with `CancellationException`, but the prompt stays and the user's answer is still recorded by the OS. The next `status()` call returns the answer. A library should serialize requests (a `Mutex` per permission or global), because iOS shows one system alert at a time and a second request for the same permission does not prompt again.
- Prefer `suspendCancellableCoroutine` plus a resume-once guard over `suspendCoroutine`. moko's use of `suspendCoroutine` means a callback that fires twice crashes ("Already resumed"), and a callback that never fires hangs forever with no cancellation path (see moko #177 in section 3).

### Gaps
- No Apple document found that names the exact queue for `AVCaptureDevice.requestAccess`, `PHPhotoLibrary.requestAuthorization` or `UNUserNotificationCenter` completion handlers. Apple only implies "arbitrary" through `@Sendable`. Treat them as arbitrary.
- No Kotlin doc read in this session that states the current-MM thread-safety of `Continuation.resume` from foreign threads (background knowledge only).

---

## 2. Delegate-based permissions (CLLocationManager, CBCentralManager) and implementing ObjC protocols in Kotlin

### Takeaway
Location and Bluetooth are not completion-handler APIs. Their result arrives through a delegate that must be strongly retained, together with its manager, until the answer comes. `locationManagerDidChangeAuthorization` fires once when the manager is created (with the current status) and then only on real status changes. If the user's choice does not change the status, no callback is delivered at all, so a naive "await next callback" can return a stale status or hang forever. For Bluetooth, `CBManager.authorization` (class property) reads the status without prompting; creating a `CBCentralManager` is what triggers the prompt.

### Cited Findings
- `locationManagerDidChangeAuthorization(_:)`: "The system calls this method when the app creates the related object's CLLocationManager instance, and when the app's authorization status changes." Also: "If the user's choice doesn't change the authorization status after you call the requestWhenInUseAuthorization() or requestAlwaysAuthorization() method, the location manager doesn't report the current authorization status to this method—the location manager only reports changes." — [Apple docs](https://developer.apple.com/documentation/corelocation/cllocationmanagerdelegate/locationmanagerdidchangeauthorization(_:))
- CLLocationManager: "Assign the delegate immediately… because the system reports the app's authorization status to the delegate's locationManagerDidChangeAuthorization(_:) method after the location manager finishes initializing itself. Core Location calls the methods of your delegate object using the RunLoop of the thread on which you initialized the CLLocationManager object. That thread must itself have an active RunLoop, like the one found in your app's main thread." — [Apple docs: CLLocationManager](https://developer.apple.com/documentation/corelocation/cllocationmanager)
- `requestWhenInUseAuthorization()`: "Your app must be in the foreground to show a location authorization prompt." Also: "If the initial authorization status is anything other than notDetermined, this method does nothing and doesn't call the … delegate method." "Allow Once" grants temporary When In Use that "expires when the app is no longer in use, reverting to Not Determined" — [Apple docs](https://developer.apple.com/documentation/corelocation/cllocationmanager/requestwheninuseauthorization())
- `requestAlwaysAuthorization()` details — [Apple docs](https://developer.apple.com/documentation/corelocation/cllocationmanager/requestalwaysauthorization()):
  - It may be called only from `notDetermined` or `authorizedWhenInUse`. "Core Location limits calls to requestAlwaysAuthorization(). After your app calls this method, further calls have no effect."
  - Upgrade prompt from When In Use: "Keep Only While Using → Core Location leaves the authorization as When In Use. The delegate doesn't receive any updates."
  - After "Allow Once", Core Location ignores further `requestAlwaysAuthorization()` calls.
  - A direct request from `notDetermined` shows the When-In-Use prompt first. "Allow While Using App" gives Provisional Always, and "The delegate receives authorizedAlways". The second (Always) prompt appears later, "typically… when your app isn't running".
  - Both `NSLocationAlwaysUsageDescription` and `NSLocationWhenInUseUsageDescription` (Apple's current docs name the former as the Always key) must be present.
- moko `LocationManagerDelegate` is an `internal class … : NSObject(), CLLocationManagerDelegateProtocol` with `@ObjCName("LocationManagerDelegate")`. It owns `private val locationManager = CLLocationManager()`, sets `delegate = this` in `init`, stores one nullable `callback`, and in `locationManagerDidChangeAuthorization` invokes the callback then sets it to null. It is held in a file-level singleton `private val locationManagerDelegate = LocationManagerDelegate()`, which retains the delegate for the app's lifetime. Requests use `suspendCoroutine { requestWhenInUseAuthorization { cont.resume(it) } }`, then recurse on the new status — [moko LocationManagerDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationManagerDelegate.kt), [LocationPermission.ios.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-location/src/iosMain/kotlin/dev/icerock/moko/permissions/location/LocationPermission.ios.kt)
- moko issue #177, "Requesting location permission suspends forever on iOS": "The continuation … suspends forever on the second recursion. Possibly the continuation in the callback is never resumed (possibly being overwritten)". Release 0.20.0 lists "#177 fix ios suspend on location request" — [moko #177](https://github.com/icerockdev/moko-permissions/issues/177), [moko release 0.20.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.20.0)
- moko issue #129: on the first iOS location request, `providePermission()` never returns even when the user grants. A workaround posted in the thread checks the state first and launches on another dispatcher — [moko #129](https://github.com/icerockdev/moko-permissions/issues/129)
- moko issue #149 (crash "unknown location authorization status") and #148 (deprecated `authorizationStatus()` class method) — [moko #149](https://github.com/icerockdev/moko-permissions/issues/149), [moko #148](https://github.com/icerockdev/moko-permissions/issues/148)
- Calf `BackgroundLocationPermissionHelper` keeps `CLLocationManager` and a separate `BackgroundLocationManagerDelegate : NSObject(), CLLocationManagerDelegateProtocol` as instance fields. It implements the deprecated `locationManager(_:didChangeAuthorizationStatus:)` and treats any non-`authorizedAlways` callback as `false`. The creation-time callback can therefore report `false` if a request is pending, although Calf sets `onPermissionResult` only when launching the request — [Calf BackgroundLocationPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/background-location/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/BackgroundLocationPermissionHelper.kt)
- `CBManager.authorization` (class property): "You can also use it to check the app's authorization status before creating a CBManager instance. The initial value of this property is notDetermined." — [Apple docs](https://developer.apple.com/documentation/corebluetooth/cbmanager/authorization-swift.type.property)
- `NSBluetoothAlwaysUsageDescription`: "This key is required if your app uses the device's Bluetooth interface" — [Apple docs](https://developer.apple.com/documentation/bundleresources/information-property-list/nsbluetoothalwaysusagedescription)
- moko Bluetooth creates `CBCentralManager(object : NSObject(), CBCentralManagerDelegateProtocol { … continuation.resume(central.state) }, null)` inside `suspendCoroutine` without storing the manager anywhere. It maps the power state (`PoweredOff` → `DeniedException`, `Unsupported` → `DeniedAlways`), and `getPermissionState` treats `CBManagerAuthorizationRestricted` as Granted — [moko BluetoothPermissionDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-bluetooth/src/iosMain/kotlin/dev/icerock/moko/permissions/bluetooth/BluetoothPermissionDelegate.kt)
- moko issues #164, #119 and #100: Bluetooth stays `NotDetermined`/not granted on iOS even after the user allows. A commenter says moko "retrieves the actual states of the bluetooth" wrongly — [moko #164](https://github.com/icerockdev/moko-permissions/issues/164), [moko #119](https://github.com/icerockdev/moko-permissions/issues/119), [moko #100](https://github.com/icerockdev/moko-permissions/issues/100)
- Calf `BluetoothPermissionHelper` (current) behaves as follows — [Calf BluetoothPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/bluetooth/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/BluetoothPermissionHelper.kt):
  - It returns immediately if `CBManager.authorization != NotDetermined`.
  - Otherwise it stores the manager in a field ("create and retain CBCentralManager needed to trigger permission dialog").
  - It ignores `centralManagerDidUpdateState` while `state == Unknown`.
  - If authorization is still `NotDetermined`, it calls `scanForPeripheralsWithServices(null, null)` and re-checks after 2 s with `dispatch_after`, resolving only when the status is determined.
  - It uses a `callbackFired` flag to resolve once, then calls `stopScan()` and drops the manager.
- Kotlin interop: "Swift/Objective-C classes and protocols can be subclassed with a Kotlin `final` class". An overriding method "must have the same parameter names as the overridden one". `@protocol Foo` is imported as `interface FooProtocol`. "To override different methods with clashing Kotlin signatures, you can add the `@ObjCSignatureOverride` annotation" — [Kotlin docs: ObjC interop](https://kotlinlang.org/docs/native-objc-interop.html)
- `@ObjCSignatureOverride` is in `kotlinx.cinterop` and available since Kotlin 2.0. Before that, the workaround was `@Suppress("CONFLICTING_OVERLOADS")`. A CoreBluetooth example applies it to `centralManager(…, didDisconnectPeripheral:, error:)` — [Kotlin API ref](https://kotlinlang.org/api/core/kotlin-stdlib/kotlinx.cinterop/-obj-c-signature-override/), [kotlinlang Slack thread](https://slack-chats.kotlinlang.org/t/16048965/i-m-trying-to-implement-a-bluetooth-solution-using-platform-)

### Inferences
- Location algorithm that avoids moko's bugs:
  1. Run on `Dispatchers.Main`, because the run loop of the creating thread is used.
  2. Create one long-lived `CLLocationManager` and delegate per controller. Keep it in a field, or a process singleton as moko does.
  3. Swallow the creation-time callback by arming the waiter only after the manager exists, and by ignoring callbacks whose status equals the status read just before `request…()`.
  4. Call `request…()`.
  5. Resume on the first callback with a different status.
  6. Also resume on `UIApplicationDidBecomeActiveNotification` after the prompt closes, re-reading `manager.authorizationStatus`. This covers the documented "no callback if the status doesn't change" cases: "Keep Only While Using", a repeated `requestAlwaysAuthorization`, and calls after Allow Once.
  7. Short-circuit without calling the API when the status is not `notDetermined` (When-In-Use request), or not in {`notDetermined`, `authorizedWhenInUse`} (Always request), because those calls are documented no-ops.
- `requestAlwaysAuthorization()` is one-shot per install. The library should track in memory whether it already asked during this process, so it can return immediately instead of waiting. It should treat `authorizedAlways` received right after a When-In-Use prompt as "provisional" (Apple's wording), which may later degrade to When In Use.
- Bluetooth: for `status()`, read only `CBManager.authorization`, which never prompts. For `request()`, retain a `CBCentralManager` in a field (moko's unretained manager is a likely cause of the never-resolving or NotDetermined reports). Wait in `centralManagerDidUpdateState` for `state != Unknown`, then re-read `CBManager.authorization`. Keep power state (on/off/unsupported) separate from authorization. A permission library should not report "powered off" as "denied".
- Delegate classes must be `final` `NSObject()` subclasses that implement `…DelegateProtocol`. Keep them `internal`, so they are not exported to the Swift header (moko adds `@ObjCName`). If you need several overloads of `centralManager(...)` or `locationManager(...)`, annotate them with `@ObjCSignatureOverride`.
- Avoid a delegate → Kotlin lambda → controller → manager → delegate cycle that includes an ObjC object, because it cannot be collected. Clear the stored callback after resuming, and set `manager.delegate = null` when the controller is disposed. `delegate` is a weak property in UIKit and Core Location by Apple convention (background knowledge), so the Kotlin side must hold the delegate strongly.

### Gaps
- No Apple doc statement found that "creating CBCentralManager triggers the Bluetooth prompt". This is widely reported, and Calf's comment relies on it, but the `init(delegate:queue:)` doc page only points to a legacy guide.
- Whether `centralManagerDidUpdateState` reliably fires again after the user answers (versus Calf's 2 s polling workaround) is not documented. Calf's polling suggests it does not always fire.
- No source found on `CBCentralManagerOptionShowPowerAlertKey` for suppressing the "Turn on Bluetooth" alert during a permission request.

---

## 3. How moko-permissions and Calf implement iOS, and the bugs they hit

### Takeaway
Both libraries use one Kotlin "delegate/helper" object per permission type behind a registry. moko is coroutine-based (`suspendCoroutine` plus exceptions for denial). Calf is callback-based with Compose state and a lifecycle refresh. Their bug history is a checklist of what to design out: unhandled new enum cases crashing through `error("unknown …")`, continuations that never resume, unretained managers, denial reported as an exception instead of a value, deprecated `openURL`, and status semantics such as `restricted` treated as granted.

### Cited Findings
- moko structure: per-permission modules (`permissions-camera`, `-location`, `-bluetooth`, `-contacts`, `-gallery`, `-motion`, `-notifications`, `-microphone`, `-storage`, `-avfoundation`), each with an `actual val xxxDelegate: PermissionDelegate`. The iOS `PermissionsController` just calls `permission.delegate.providePermission()` or `getPermissionState()` — [moko repo tree](https://github.com/icerockdev/moko-permissions/tree/master), [PermissionsController.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions/src/iosMain/kotlin/dev/icerock/moko/permissions/ios/PermissionsController.kt)
- moko release 0.19.0: "#11 #103 #142 split library to multiple modules with specific permissions to solve AppStore warnings" and "#149 fix restricted state crash on iOS". 0.20.0: "#177 fix ios suspend on location request", "#141 fix ios crash on deny remote notification", "#148 migrate iOS location api from deprecated", "#145 separate read and write contacts" — [release 0.19.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.19.0), [release 0.20.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.20.0)
- moko Gallery maps only `Authorized`, `NotDetermined` and `Denied`, with `else -> error("unknown gallery authorization status $status")`. `PHAuthorizationStatusLimited` (iOS 14+) is not handled. It uses the legacy `PHPhotoLibrary.requestAuthorization(handler)` without an access level — [moko GalleryPermissionDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-gallery/src/iosMain/kotlin/dev/icerock/moko/permissions/gallery/GalleryPermissionDelegate.kt). Issue "Allow limit access Gallery" (open): a user who chose limited access gets `DeniedAlwaysException` — [moko #132](https://github.com/icerockdev/moko-permissions/issues/132)
- moko Contacts crashed on iOS 18 with "unknown … authorization status 4", which is `CNAuthorizationStatusLimited`. A commenter reports the crash persisted in 0.19.1 on the `providePermission` path — [moko #153](https://github.com/icerockdev/moko-permissions/issues/153)
- moko notifications: the request uses `requestAuthorizationWithOptions(Sound|Alert|Badge|CarPlay)` and maps `isOk && error == null` to Authorized, everything else to Denied. Status is read with `getNotificationSettingsWithCompletionHandler`. `Provisional` and `Ephemeral` count as Granted — [moko RemoteNotificationPermissionDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-notifications/src/iosMain/kotlin/dev/icerock/moko/permissions/notifications/RemoteNotificationPermissionDelegate.kt). Issue #141: tapping "Don't Allow" crashed the app with "Uncaught Kotlin exception: kotlin.IllegalStateException: notifications permission failed" (fixed in 0.20.0) — [moko #141](https://github.com/icerockdev/moko-permissions/issues/141)
- moko Motion `providePermission()` calls `CMMotionActivityManager().queryActivityStartingFromDate(now, now, mainQueue) { _, _ -> }` and returns immediately without waiting for the user. `Restricted` maps to Granted — [moko MotionPermission.ios.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-motion/src/iosMain/kotlin/dev/icerock/moko/permissions/motion/MotionPermission.ios.kt)
- moko AVFoundation maps `AVAuthorizationStatusRestricted -> PermissionState.Granted`, and maps user denial of the prompt to `DeniedAlwaysException` — [moko AVCaptureDelegate.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions-avfoundation/src/iosMain/kotlin/dev/icerock/moko/permissions/avfoundation/AVCaptureDelegate.kt)
- moko `openAppSettings()` now calls `UIApplication.sharedApplication.openURL(settingsUrl, mapOf<Any?, Any>(), null)` (the 3-argument form). Issue #128 reported iOS 18 failing with "BUG IN CLIENT OF UIKIT: The caller of UIApplication.openURL(_:) needs to migrate to the non-deprecated UIApplication.open(_:options:completionHandler:). Force returning false (NO)." Issue #185 (open) reports that on iOS 26 the app is "Unable to jump to location settings" — [moko PermissionsController.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions/src/iosMain/kotlin/dev/icerock/moko/permissions/ios/PermissionsController.kt), [moko #128](https://github.com/icerockdev/moko-permissions/issues/128), [moko #185](https://github.com/icerockdev/moko-permissions/issues/185)
- Calf structure: `PermissionHelper` interface with `launchPermissionRequest(onPermissionResult: (Boolean) -> Unit)` and `getPermissionStatus(onPermissionResult: (PermissionStatus) -> Unit)`. A `PermissionDelegateRegistry.register(permission) { Helper() }` is called from each per-permission module (`registerFineLocationPermission`, `registerBluetoothScanPermission`, …). Fallbacks are `GrantedPermissionHelper` and `NotGrantedPermissionHelper`. `handleLaunchPermissionRequest` first reads the status: Granted → true; `Denied(shouldShowRationale = true)` → false without prompting; otherwise it launches the request — [Calf PermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/PermissionHelper.kt), [Calf LocationPermissions.ios.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/location/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/LocationPermissions.ios.kt), [Calf BluetoothPermissions.ios.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/bluetooth/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/BluetoothPermissions.ios.kt)
- Calf on iOS encodes "never asked" as `Denied(shouldShowRationale = false)` and "denied" as `Denied(shouldShowRationale = true)`, reusing Android's rationale flag to carry iOS's `notDetermined` versus `denied`. It runs `PermissionLifecycleCheckerEffect(permissionState)` to "Refresh the permission status when the lifecycle is resumed". `openAppSettings()` uses `UIApplicationOpenNotificationSettingsURLString` for notification permissions on iOS 16+, else `UIApplicationOpenSettingsURLString`, guarded by `canOpenURL` — [Calf MutablePermissionState.ios.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/MutablePermissionState.ios.kt), [Calf BackgroundLocationPermissionHelper.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/background-location/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/helper/BackgroundLocationPermissionHelper.kt)

### Inferences
- Design rules distilled from these bugs:
  - Never call `error()` or `throw` on an unknown native enum value. Map to a safe fallback and log. Apple keeps adding states: Photos `limited` (iOS 14), Contacts `limited` (iOS 18), notification `provisional` and `ephemeral`, location provisional Always.
  - Return denial as a value (`PermissionStatus.Denied`), not as an exception.
  - Model `limited` as its own status (or `Granted(limited = true)`), not as Granted and not as Denied.
  - Model `restricted` (parental controls or MDM) separately. It is not grantable by the user, so treating it as Granted, as moko does for camera, motion and Bluetooth, is wrong. It is closer to "permanently denied, and Settings won't help".
  - Motion and similar "prompt via a side-effect API" permissions must wait for the system's answer: re-read `CMMotionActivityManager.authorizationStatus()` after the query handler or on didBecomeActive.
- moko's "file-level singleton delegate" is a simple and correct way to retain a CLLocationManager. Its failures came from callback bookkeeping (overwritten callback, recursion, no handling of "no change → no callback"), not from retention.

### Gaps
- I did not read Calf's camera, photos, notification or motion iOS helpers. Only the location, background-location, Bluetooth and core files were read.
- No public fix or root cause was found for moko #185 (iOS 26 cannot open location settings).

---

## 4. Info.plist usage strings: crash behavior and runtime detection

### Takeaway
Calling a protected API without its `NS…UsageDescription` key terminates the app: TCC kills it with a `__TCC_CRASHING_DUE_TO_PRIVACY_VIOLATION__` frame, and AVFoundation "raises an exception". A library can and should pre-check `NSBundle.mainBundle.objectForInfoDictionaryKey(key)` before calling the API. It can then fail fast with a clear Kotlin error such as `MissingUsageDescriptionException("NSCameraUsageDescription")` instead of an opaque crash.

### Cited Findings
- AVCaptureDevice.requestAccess: "Your app must provide an explanation for its use of capture devices using the NSCameraUsageDescription and NSMicrophoneUsageDescription Info.plist keys… Calling this method or attempting to start a capture session without a usage description raises an exception." — [Apple docs](https://developer.apple.com/documentation/avfoundation/avcapturedevice/requestaccess(for:completionhandler:))
- Apple QA1937 "Resolving the Privacy-Sensitive Data App Rejection": an app that accesses privacy-sensitive data without a usage description will exit. All usage descriptions, including those for access from a framework, are declared in the app's Info.plist, and the app is responsible for access by third-party libraries. Localized strings go in InfoPlist.strings in addition to the Info.plist entry — [Apple QA1937](https://developer.apple.com/library/archive/qa/qa1937/_index.html)
- Developer reports show the crash symbol `__TCC_CRASHING_DUE_TO_PRIVACY_VIOLATION__` and the message about accessing "privacy-sensitive data without a usage description", for example for a missing `NSMotionUsageDescription` — [Apple forums 728814](https://developer.apple.com/forums/thread/728814), [Apple forums 772709](https://developer.apple.com/forums/thread/772709)
- `requestWhenInUseAuthorization`: "the presence of that key is required when calling this method". `requestAlwaysAuthorization` requires both the Always and WhenInUse keys — [Apple docs](https://developer.apple.com/documentation/corelocation/cllocationmanager/requestwheninuseauthorization()), [Apple docs](https://developer.apple.com/documentation/corelocation/cllocationmanager/requestalwaysauthorization())
- Photos: adding `PHPhotoLibraryPreventAutomaticLimitedAccessAlert = true` to Info.plist stops the system from automatically presenting the limited-library selection prompt — [Apple docs: PHAuthorizationStatus.limited](https://developer.apple.com/documentation/photos/phauthorizationstatus/limited)
- moko maintainer's position on plist keys for unused permissions (pre-split): "in our apps we just add mock description inside Info.plist and all ok" — [moko #103](https://github.com/icerockdev/moko-permissions/issues/103)

### Inferences
- Runtime check (Kotlin):
  ```kotlin
  private fun requireUsageKey(vararg keys: String) {
      val missing = keys.filter { NSBundle.mainBundle.objectForInfoDictionaryKey(it) == null }
      if (missing.isNotEmpty()) throw MissingUsageDescriptionException(missing)   // or return a Status.Misconfigured
  }
  ```
  Call it in `request()` before touching the framework: camera → `NSCameraUsageDescription`; mic → `NSMicrophoneUsageDescription`; location → `NSLocationWhenInUseUsageDescription` (+ `NSLocationAlwaysAndWhenInUseUsageDescription` for Always); photos → `NSPhotoLibraryUsageDescription` / `NSPhotoLibraryAddUsageDescription`; contacts → `NSContactsUsageDescription`; Bluetooth → `NSBluetoothAlwaysUsageDescription`; motion → `NSMotionUsageDescription`; ATT → `NSUserTrackingUsageDescription`; calendar (iOS 17+) → `NSCalendarsFullAccessUsageDescription` / `NSCalendarsWriteOnlyAccessUsageDescription`. Notifications need no key.
  `status()` APIs (`authorizationStatusForMediaType`, `CBManager.authorization`, `CLLocationManager().authorizationStatus`) generally do not prompt. The crash reports above all come from request or use calls. It is still safest to apply the check in `request()` only.
- `objectForInfoDictionaryKey` reads the main bundle's Info.plist and returns the localized value when InfoPlist.strings exists. The presence check therefore matches what TCC needs, which is the key in Info.plist. In unit tests (`iosSimulatorArm64Test`), the main bundle is the test runner, so the check should be injectable or disabled in tests.
- In debug builds, consider `assert`/log at controller construction time for every registered permission module. A missing key is then caught before the user ever taps.

### Gaps
- I did not find Apple documentation of the exact TCC crash message text, only forum reports.

---

## 5. App lifecycle: system prompt makes the app inactive, Settings changes may kill the app, re-checking on foreground

### Takeaway
Showing a system permission alert moves the app to inactive (`willResignActive`). In Compose Multiplatform that is `ON_PAUSE`, and dismissing the alert gives `didBecomeActive`, which is `ON_RESUME`. Changing some privacy permissions in Settings terminates the running app with SIGKILL. This is real but poorly documented; even `simctl` says "Some permission changes will terminate the application if running." The library must therefore re-read status on launch and on every `didBecomeActive`/`ON_RESUME`, never cache status across process lifetime, and offer a `Flow` driven by `NSNotificationCenter`.

### Cited Findings
- Compose Multiplatform iOS lifecycle mapping: `willResignActive` → `ON_PAUSE` (RESUMED→STARTED), `didBecomeActive` → `ON_RESUME` (STARTED→RESUMED), `didEnterBackground` → `ON_STOP`, `willEnterForeground` → `ON_START` — [CMP docs source: compose-lifecycle.md](https://github.com/JetBrains/kotlin-multiplatform-dev-docs/blob/master/topics/compose/compose-lifecycle.md) (published at [kotlinlang.org/docs/multiplatform/compose-lifecycle.html](https://kotlinlang.org/docs/multiplatform/compose-lifecycle.html))
- Apple DTS (Quinn) on the termination: "access control is typically checked when you 'open' a resource… OTOH user expectation is that, if they change a privacy setting, the change will take place immediately", and "I agree that this could be documented better". The thread reports it for Photos, Camera and Microphone (2016–2021), and a biometrics case causing a restart. A documentation bug FB9585153 was filed — [Apple forums 64740](https://developer.apple.com/forums/thread/64740)
- A forum user (not Apple) states: "Whenever privacy settings on your app are changed in Settings.app, Springboard will restart the app via SIGKILL." Stack Overflow answers list Address Book/Contacts, Calendars, Reminders, Camera, Photos and Microphone — [Apple forums 64740](https://developer.apple.com/forums/thread/64740), [SO archive: app is forced to restart by iOS with new privacy settings](https://kaweah.freedombox.rocks/kiwix/content/stackoverflow.com_en_all_2023-11/questions/53426277/app-is-forced-to-restart-by-ios-with-new-privacy-settings)
- `xcrun simctl help privacy` (Xcode 27.2): "Some permission changes will terminate the application if running." — local command output, Xcode 27.2 (27B52) on this machine
- Location authorization changes, including Settings toggles, the global Location Services switch and Reset Location & Privacy, are delivered to `locationManagerDidChangeAuthorization` "whether your app runs in the foreground or in the background" — [Apple docs](https://developer.apple.com/documentation/corelocation/cllocationmanagerdelegate/locationmanagerdidchangeauthorization(_:))
- `requestWhenInUseAuthorization`: "Your app must be in the foreground to show a location authorization prompt." — [Apple docs](https://developer.apple.com/documentation/corelocation/cllocationmanager/requestwheninuseauthorization())
- Calf refreshes status on lifecycle resume through `PermissionLifecycleCheckerEffect` — [Calf MutablePermissionState.ios.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/MutablePermissionState.ios.kt)
- An Apple forum thread asks whether camera permission resetting to `notDetermined` on iOS 26 is expected. No Apple confirmation appeared in the results — [Apple forums 849930](https://developer.apple.com/forums/thread/849930)

### Inferences
- Observation API from Kotlin (sketch):
  ```kotlin
  fun observe(p: Permission): Flow<PermissionStatus> = callbackFlow {
      trySend(status(p))
      val token = NSNotificationCenter.defaultCenter.addObserverForName(
          name = UIApplicationDidBecomeActiveNotification, `object` = null,
          queue = NSOperationQueue.mainQueue) { _ -> launch { send(status(p)) } }
      awaitClose { NSNotificationCenter.defaultCenter.removeObserver(token) }
  }.distinctUntilChanged()
  ```
  For location, also emit from the `locationManagerDidChangeAuthorization` delegate. For Bluetooth, use `centralManagerDidUpdateState` only if a manager already exists; do not create one just to observe, because that would prompt.
- `didBecomeActive` fires after every system alert closes, including our own permission prompt and unrelated alerts. Compose code that refreshes on `ON_RESUME` will refresh right after a request, which is harmless and even useful. A request that is in flight should own the result, though, and observers should be deduplicated with `distinctUntilChanged`.
- Because the process may be killed after a Settings change, `openSettings()` cannot be awaited for "user came back with a new status" reliably. Expose it as fire-and-forget, and document that the next value may arrive in a new process (observe on launch). Apps should persist UI state before sending users to Settings.
- Do not treat `ON_PAUSE` during a request as "user left". On iOS it is the alert.

### Gaps
- There is no authoritative, current (iOS 18–26) Apple list of which privacy services kill the app on change. Evidence is DTS confirmation of the behavior plus user reports (Photos, Camera, Microphone, Contacts, Calendars, Reminders). Location is delivered by callback, which suggests it does not kill, but this was not verified.
- Not verified whether granting (as opposed to revoking) in Settings also kills the app on current iOS.

---

## 6. Opening Settings from Kotlin

### Takeaway
Use the 3-argument `UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = …)`, which is the ObjC `openURL:options:completionHandler:` and Swift `open(_:options:completionHandler:)`, with `UIApplicationOpenSettingsURLString`, or `UIApplicationOpenNotificationSettingsURLString` for notifications. The 1-argument `openURL(url)` is deprecated and is forced to return NO on iOS 18+.

### Cited Findings
- `openSettingsURLString`: "Create a URL from this value and pass it to the open(_:options:completionHandler:) method to launch the Settings app and display your app's custom settings" — [Apple docs](https://developer.apple.com/documentation/uikit/uiapplication/opensettingsurlstring)
- `openNotificationSettingsURLString`: deep links "to your app's notification settings in the Settings app", using the same `open(_:options:completionHandler:)` — [Apple docs](https://developer.apple.com/documentation/uikit/uiapplication/opennotificationsettingsurlstring)
- `open(_:options:completionHandler:)`: "If no app is capable of handling the specified scheme, the completion handler is called with the success parameter set to false". Its completion is `@MainActor` — [Apple docs](https://developer.apple.com/documentation/uikit/uiapplication/open(_:options:completionhandler:))
- iOS 18 log line: "BUG IN CLIENT OF UIKIT: The caller of UIApplication.openURL(_:) needs to migrate to the non-deprecated UIApplication.open(_:options:completionHandler:). Force returning false (NO)." An Apple DTS reply says the closure-less method is deprecated and nonfunctional — [moko #128](https://github.com/icerockdev/moko-permissions/issues/128), [Apple forums 763568](https://developer.apple.com/forums/thread/763568)
- A related report says the "Settings" button on the system location alert did nothing on iOS 18 and logged the same UIKit warning — [Apple forums 773487](https://developer.apple.com/forums/thread/773487)
- moko uses `openURL(settingsUrl, mapOf<Any?, Any>(), null)`. Calf uses `openURL(settingsUrl, emptyMap<Any?, String>(), null)` after `canOpenURL`, choosing the notification URL on iOS 16+ — [moko PermissionsController.kt](https://github.com/icerockdev/moko-permissions/blob/master/permissions/src/iosMain/kotlin/dev/icerock/moko/permissions/ios/PermissionsController.kt), [Calf MutablePermissionState.ios.kt](https://github.com/MohamedRejeb/Calf/blob/main/calf-permissions/core/src/iosMain/kotlin/com.mohamedrejeb.calf/permissions/MutablePermissionState.ios.kt)

### Inferences
- With an iOS 18 minimum, no version check is needed for the notification URL. Return `Boolean` via `suspendCancellableCoroutine` on the completion handler, so callers learn whether Settings actually opened.
- `openURL` must be called on main (UIKit), so wrap it in `withContext(Dispatchers.Main)`.

### Gaps
- No iOS-26-specific behavior was confirmed (moko #185 is open without diagnosis). It is also unknown whether a deep link straight to the app's Location page is possible; Apple offers no public URL for that.

---

## 7. Linking, App Store static analysis (ITMS-90683) and per-permission modules

### Takeaway
App Store Connect runs an automated check on the uploaded binary, not on source code. If the binary "references one or more APIs that access sensitive user data" (or has a matching entitlement) and Info.plist lacks the corresponding purpose string, the upload gets ITMS-90683, even if the code is never executed. This is why monolithic permission libraries forced every app to declare camera, contacts, motion, Bluetooth and other strings, and why moko (0.19.0), Calf and Flutter's permission_handler split permissions into separately included units. A KMP permission library should do the same: a Compose-free core with zero privacy-framework references, plus one Gradle module per privacy framework.

### Cited Findings
- ITMS-90683 text, as quoted by a developer: "Your app's code references one or more APIs that access sensitive user data, or the app has one or more entitlements that permit such access. The Info.plist file … should contain a NSCameraUsageDescription key… If you're using external libraries or SDKs, they may reference APIs that require a purpose string. While your app might not use these APIs, a purpose string is still required." The developer only used the microphone. Adding the camera string made the build pass, and reverting brought the error back — [Apple forums 744965](https://developer.apple.com/forums/thread/744965)
- moko #103 (pre-split): an app using only location was rejected for missing `NSContactsUsageDescription`, `NSMotionUsageDescription` and `NSBluetoothAlwaysUsageDescription`. Apple said "While your app might not use these APIs a purpose string is still required." — [moko #103](https://github.com/icerockdev/moko-permissions/issues/103)
- moko #142: an app was "rejected by App Store Connect because Info.plist keys for NSContactsUsageDescription and NSMotionUsageDescription were missing… despite not using these features" — [moko #142](https://github.com/icerockdev/moko-permissions/issues/142)
- moko #11, opened early in the project's history: "Apple require to set all permissions descriptions in Info.plist on iOS because artifact have code for all permissions. We should refactor library to support attach only necessary permissions modules". The fix was the module split in 0.19.0 (2025-02-08) — [moko #11](https://github.com/icerockdev/moko-permissions/issues/11), [release 0.19.0](https://github.com/icerockdev/moko-permissions/releases/tag/release%2F0.19.0)
- Flutter permission_handler: its README states (now struck through) that "the static code analyzer (run by Apple upon App submission) detects this", which was why all permissions had to be declared. It solved the problem with Podfile preprocessor macros (`PERMISSION_CAMERA=1`, …) and since 8.0.0 "by default excludes all permissions". Its SwiftPM section notes that merged plists can be "grounds for App Store rejection (ITMS-90683)" — [permission_handler README](https://github.com/Baseflow/flutter-permission-handler/blob/main/permission_handler/README.md)
- Secondary sources, not Apple, describe the check as symbol-based on the linked binary, so grepping source finds nothing. They report that SDKs linking CoreBluetooth, AVFoundation or CoreLocation can trigger it with dormant code paths, and that InfoPlist.strings alone does not satisfy it — [ptkd.com guide](https://ptkd.com/journal/how-to-fix-itms-90683-missing-purpose-string-in-info-plist), [ptkd.com Bluetooth guide](https://ptkd.com/journal/how-to-fix-itms-90683-missing-purpose-string-for-bluetooth)
- Kotlin/Native linker internals — [DependenciesTracker.kt](https://github.com/JetBrains/kotlin/blob/master/kotlin-native/backend.native/compiler/ir/backend.native/src/org/jetbrains/kotlin/backend/konan/DependenciesTracker.kt), [Linker.kt](https://github.com/JetBrains/kotlin/blob/master/kotlin-native/backend.native/compiler/ir/backend.native/src/org/jetbrains/kotlin/backend/konan/Linker.kt):
  - `DependenciesTracker` records `usedNativeDependencies` and computes `nativeDependenciesToLink = usefulLibrariesInRTO.filter { it.isExplicitlySpecifiedByUserInCLIArgument || it in usedNativeDependencies }`.
  - `Linker.kt` takes `libraryProvidedLinkerFlags` (the `linkerOpts` of platform/cinterop klibs, such as `-framework X`) only from tracked native dependencies.
  - It passes `-dead_strip` when linking dynamic frameworks.
  - For `produceStaticFramework`, the output kind is `STATIC_LIBRARY`.

### Inferences
- Mechanism, synthesized: what Apple scans is the final app binary, including embedded frameworks, for references to protected classes or selectors (such as `CNContactStore`, `CMMotionActivityManager`, `CBCentralManager`, `AVCaptureDevice`, `PHPhotoLibrary`, `CLLocationManager`, `ATTrackingManager`) and linked frameworks. A KMP library's klib is compiled into the consumer's Kotlin framework. If any reachable Kotlin code references `platform.Contacts.CNContactStore`, the ObjC class reference ends up in the binary, and Contacts gets linked through the platform klib's linker options.
- Kotlin/Native does whole-program DCE and links only the platform libraries actually used, so unreferenced code from a dependency can disappear. A monolithic design still defeats this: moko's old `when (permission) { … }` dispatch made every delegate reachable as soon as the app used any permission. **Per-module splitting is the only robust guarantee.** The app adds `permission-camera` only if it uses the camera, and the core module never imports any privacy framework. This also keeps each module's README contract simple: "add module X → add plist key Y".
- Suggested iOS module ↔ framework ↔ plist mapping for this project:

  | Module | Frameworks | Keys |
  |---|---|---|
  | `-camera` / `-microphone` | AVFoundation | `NSCameraUsageDescription` / `NSMicrophoneUsageDescription` |
  | `-photos` | Photos | `NSPhotoLibraryUsageDescription`, `NSPhotoLibraryAddUsageDescription` |
  | `-location` | CoreLocation | `NSLocationWhenInUseUsageDescription` (+ `NSLocationAlwaysAndWhenInUseUsageDescription`) |
  | `-notifications` | UserNotifications | none |
  | `-contacts` | Contacts | `NSContactsUsageDescription` |
  | `-calendar` / `-reminders` | EventKit | `NSCalendarsFullAccessUsageDescription`, `NSCalendarsWriteOnlyAccessUsageDescription`, `NSRemindersFullAccessUsageDescription` |
  | `-bluetooth` | CoreBluetooth | `NSBluetoothAlwaysUsageDescription` |
  | `-motion` | CoreMotion | `NSMotionUsageDescription` |
  | `-tracking` | AppTrackingTransparency | `NSUserTrackingUsageDescription` |
  | `-speech` | Speech | `NSSpeechRecognitionUsageDescription` |

  Each module registers its handler into the core, in the style of Calf's `PermissionDelegateRegistry` or moko's per-module `actual val delegate`. Registration should be explicit, through an installer/list passed to the controller as moko's maintainer proposed in #103, rather than relying on static initializers. Kotlin/Native top-level property initialization is lazy per file, so "auto-registration on load" is unreliable.
- UserNotifications is not guarded by a purpose string, so `-notifications` could live in core. Keeping it separate is still cleaner and costs nothing.
- Splitting EventKit into calendar and reminders modules does not help ITMS-90683 if both reference `EKEventStore`. Apple's check is per-API and per-key, and it is not clear whether the scanner distinguishes entity types. Treat calendar and reminders as one module or accept both keys.

### Gaps
- Apple does not publish the exact detection algorithm: which symbols map to which keys, and whether a linked but unreferenced framework (`LC_LOAD_DYLIB` only) triggers it. Everything beyond Apple's email text comes from community reports.
- I did not empirically verify that K/N DCE removes an unused module's ObjC class references, or the `-framework` flag, in a static framework (`isStatic = true`). With static frameworks, the final link happens in Xcode, and autolinking behavior was not verified.

---

## 8. Privacy manifest (PrivacyInfo.xcprivacy) for the library

### Takeaway
A privacy manifest is needed only for required-reason APIs (file timestamps, system boot time, disk space, active keyboards, UserDefaults) or collected data. Requesting permissions does not, by itself, need one. A permission library that avoids `NSUserDefaults` and `stat`-family calls may need none. If it uses UserDefaults (for example to remember "already asked for Always"), it must declare `NSPrivacyAccessedAPICategoryUserDefaults`. KMP klibs cannot carry bundle resources, so the manifest has to end up in the consumer's framework or app. JetBrains provides a Gradle plugin for embedding manifests into Kotlin framework outputs.

### Cited Findings
- "If you upload an app to App Store Connect that uses required reason API without describing the reason in its privacy manifest file… Starting May 1, 2024, apps that don't describe their use of required reason API in their privacy manifest file aren't accepted by App Store Connect." Also: "Your third-party SDK can't rely on the privacy manifest files for apps that link the third-party SDK… to report your third-party SDK's use of required reasons API." And: "For each executable or dynamic library in an app that uses a required reason API, the bundle that includes the executable or dynamic library needs to include a privacy manifest file" — [Apple: Describing use of required reason API](https://developer.apple.com/documentation/bundleresources/describing-use-of-required-reason-api)
- Placement, invalid manifests and static libraries — [Apple: Adding a privacy manifest to your app or third-party SDK](https://developer.apple.com/documentation/bundleresources/adding-a-privacy-manifest-to-your-app-or-third-party-sdk):
  - "App Store Connect rejects app submissions that include invalid privacy manifest files."
  - "Starting February 12, 2025, apps you submit for review… must contain a valid privacy manifest file for a certain number of commonly used third-party SDKs."
  - The manifest sits at the root of an iOS framework bundle (`SampleFramework.framework/PrivacyInfo.xcprivacy`).
  - "A static library … doesn't support resources such as the privacy manifest". Apple recommends a static framework instead.
- JetBrains KMP docs — [KMP docs: Privacy manifest for iOS apps (source)](https://github.com/JetBrains/kotlin-multiplatform-dev-docs/blob/master/topics/development/multiplatform-privacy-manifest.md):
  - The App Store check is automatic and produces "ITMS-91053: Missing API declaration".
  - Kotlin code may reach required-reason APIs through `platform.posix` (for example `fstat`).
  - JetBrains offers a `required_reason_finder.py` tool and the `kotlin("apple-privacy-manifests") version "1.0.0"` plugin (`privacyManifest { embed(privacyManifest = file) }`), which copies the manifest to the correct output location.
  - Compose Multiplatform may bring `fstat`, `stat` and `mach_absolute_time` usages: use `0A2A.1` for stat/fstat and `35F9.1` for `mach_absolute_time`.
  - K/N ≤ 1.9.10's mimalloc used `mach_absolute_time`.

### Inferences
- For kmp-permission: keep the iOS code free of required-reason APIs. Store "asked once" flags in memory, or derive them from native status: iOS already reports `notDetermined` versus `denied`, unlike Android, which needs persisted "asked" flags. The library then needs no manifest of its own, and the README can state "no required-reason APIs used". If persistence is ever added through `NSUserDefaults`, ship a manifest snippet (`NSPrivacyAccessedAPICategoryUserDefaults`, reason `CA92.1`) and tell consumers to merge it into their app or framework manifest, since a klib cannot embed it.
- Data collection: a permission library does not collect or transmit data, so `NSPrivacyCollectedDataTypes` stays empty and `NSPrivacyTracking` is false.

### Gaps
- I did not verify whether Apple's February 2025 "commonly used SDKs" list contains any KMP permission library. It most likely does not, because the list targets well-known SDKs by name, but this is unconfirmed.
- The `CA92.1` reason code for UserDefaults is background knowledge; I did not re-read the key's doc page in this session.

---

## 9. Testing iOS permissions: simctl privacy, XCUITest

### Takeaway
`xcrun simctl privacy <device> grant|revoke|reset <service> <bundle-id>` pre-seeds TCC for calendar, contacts(-limited), location(-always), photos(-add), media-library, microphone, motion, reminders and siri. It does **not** list camera, notifications or Bluetooth. XCUITest's `XCUIApplication.resetAuthorizationStatus(for:)` covers camera, Bluetooth, location, photos, contacts and more, but not notifications. System alerts are handled with `addUIInterruptionMonitor` or by querying SpringBoard. Kotlin unit tests (`iosSimulatorArm64Test`) cannot answer prompts, so the platform layer should sit behind an injectable interface.

### Cited Findings
- `simctl privacy` usage, from the local tool (Xcode 27.2, 27B52):
  - Syntax: `simctl privacy <device> <action> <service> [<bundle identifier>]`.
  - Actions: `grant` ("Grant access without prompting. Requires bundle identifier"), `revoke`, and `reset` ("prompting on next use. Bundle identifier optional").
  - "Some permission changes will terminate the application if running."
  - Services: `all, calendar, contacts-limited, contacts, location, location-always, photos-add, photos, media-library, microphone, motion, reminders, siri`.
  - Warning: "Using this command to bypass those requirements can mask bugs."
- `XCUIApplication.resetAuthorizationStatus(for: XCUIProtectedResource)` exists since iOS 13.4 and Xcode 11.4 (Apple's metadata now places it in XCUIAutomation, "Xcode 16.3"). `XCUIProtectedResource` cases: `location, userTracking, contacts, calendar, reminders, photos, bluetooth, localNetwork, microphone, camera, health, homeKit, mediaLibrary, keyboardNetwork`, plus macOS-only folder and volume cases — [Apple docs: resetAuthorizationStatus(for:)](https://developer.apple.com/documentation/xcuiautomation/xcuiapplication/resetauthorizationstatus(for:)), [Apple docs: XCUIProtectedResource](https://developer.apple.com/documentation/xcuiautomation/xcuiprotectedresource)
- `addUIInterruptionMonitor(withDescription:handler:)` returns a token for unregistering. "Handlers are invoked in the reverse order in which they are added until one of the handlers returns true, indicating that it has handled the alert." — [Apple docs](https://developer.apple.com/documentation/xctest/xctestcase/adduiinterruptionmonitor(withdescription:handler:))
- moko ships a `permissions-test` module with an iOS `PermissionsControllerMock` — [moko repo tree](https://github.com/icerockdev/moko-permissions/tree/master/permissions-test)

### Inferences
- Test strategy for this repo:
  1. Unit tests in `commonTest`/`iosTest` against a fake `PlatformPermissionApi` (status provider plus requester). Cover the state machine: no-change → no-callback → resume on didBecomeActive; resume-once; unknown enum → fallback; cancellation.
  2. Sample-app UI tests or agent-device runs on the simulator. Use `simctl privacy reset all <bundle>` between runs, `grant`/`revoke` to set states for the services it supports, and `resetAuthorizationStatus(for: .camera/.bluetooth)` from XCUITest for camera and Bluetooth.
  3. Notifications cannot be reset by either tool. Reinstalling the app (`simctl uninstall` + `install`) resets notification authorization (background knowledge, unverified here).
- Because `simctl privacy grant/revoke` may terminate the running app, set permissions before launching it.

### Gaps
- I found no official source for resetting notification authorization on the simulator without reinstalling.
- I did not check whether `simctl privacy` on Xcode 27 accepts undocumented services such as `camera`. The help text does not list it.
