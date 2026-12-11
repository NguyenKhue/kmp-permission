package dev.lowtide.permission.motion

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The motion and fitness permission, as the app asks for it.
 *
 * Android: from API 29 it asks for `ACTIVITY_RECOGNITION`. Below API 29 the platform does not gate
 * activity recognition at runtime, so the status is
 * [dev.lowtide.permission.PermissionStatus.Granted] and the request asks for nothing; there is no
 * API level at which the hardware is reported missing.
 *
 * iOS: `CMMotionActivityManager.authorizationStatus()`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; a device without the activity coprocessor
 * (the simulator, for one) reads [dev.lowtide.permission.PermissionStatus.Unavailable] from
 * `isActivityAvailable()`, because no prompt can make the sensor exist. The app declares
 * `NSMotionUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.ACTIVITY_RECOGNITION" />` itself on API 29+; a
 * missing declaration makes `PermissionController.request` throw.
 */
public object MotionPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = motionHandler()
}

/**
 * The platform implementation of [MotionPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun motionHandler(): PermissionHandler
