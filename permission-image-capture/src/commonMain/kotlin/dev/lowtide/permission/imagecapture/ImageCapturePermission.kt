package dev.lowtide.permission.imagecapture

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Image Capture "read contents" permission, as the app asks for it.
 *
 * iOS 14+: `ICDeviceBrowser.contentsAuthorizationStatus`, asked with
 * `requestContentsAuthorizationWithCompletion`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 14 the
 * framework has no authorization API, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. The permission covers reading media from
 * cameras and scanners attached through Image Capture; no `Info.plist` key is needed. The app
 * also declares the Camera or Photos usage strings when it actually takes or saves media, but
 * that is its own business.
 *
 * Android: the platform has no Image Capture access, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object ImageCaptureContentsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = imageCaptureContentsHandler()
}

/**
 * The Image Capture "control device" permission, as the app asks for it.
 *
 * iOS 14+: `ICDeviceBrowser.controlAuthorizationStatus`, asked with
 * `requestControlAuthorizationWithCompletion`. It is separate from
 * [ImageCaptureContentsPermission]: reading media needs the contents grant, while taking
 * pictures, deleting files or changing settings on the device needs the control grant, and the
 * user answers each one. The mapping is the same as [ImageCaptureContentsPermission]'s.
 *
 * Android: the platform has no Image Capture access, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and the request asks for nothing.
 */
public object ImageCaptureControlPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = imageCaptureControlHandler()
}

/**
 * The platform implementation of [ImageCaptureContentsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun imageCaptureContentsHandler(): PermissionHandler

/**
 * The platform implementation of [ImageCaptureControlPermission].
 *
 * An `expect` function for the same reason as [imageCaptureContentsHandler].
 */
internal expect fun imageCaptureControlHandler(): PermissionHandler
