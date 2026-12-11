package dev.lowtide.permission.focus

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Focus status permission, as the app asks for it.
 *
 * iOS 15+: `INFocusStatusCenter.defaultCenter.authorizationStatus`, asked with
 * `requestAuthorizationWithCompletionHandler`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 15 the
 * framework does not exist, so the status is [dev.lowtide.permission.PermissionStatus.Unavailable].
 * The app declares `NSFocusStatusUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * The app must also enable the Communication Notifications capability in Xcode, which adds the
 * entitlement `com.apple.developer.usernotifications.communication` to its signature. Without the
 * entitlement the request fails without showing a prompt, and the status keeps reading whatever
 * the OS reports — `notDetermined` forever, which no prompt can ever leave.
 *
 * Android: the platform has no Focus status, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object FocusStatusPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = focusHandler()
}

/**
 * The platform implementation of [FocusStatusPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun focusHandler(): PermissionHandler
