package dev.lowtide.permission.camera

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The camera permission, as the app asks for it.
 *
 * Android: `android.permission.CAMERA`. Its status is [dev.lowtide.permission.PermissionStatus.Unavailable]
 * when the device has no camera and [dev.lowtide.permission.PermissionStatus.Restricted] when a device
 * policy turns the camera off, so the UI can hide or explain the feature instead of offering a prompt
 * that cannot help.
 *
 * iOS: `AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)`. It never reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable] — every iOS 18.2 device has a camera, and
 * the simulator still shows the prompt — and a camera blocked by a policy reads
 * [dev.lowtide.permission.PermissionStatus.Restricted]. The app declares
 * `NSCameraUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * On Android the app must declare `<uses-permission android:name="android.permission.CAMERA" />`
 * itself; a missing declaration makes `PermissionController.request` throw.
 */
public object CameraPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = cameraHandler()
}

/**
 * The platform implementation of [CameraPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun cameraHandler(): PermissionHandler
