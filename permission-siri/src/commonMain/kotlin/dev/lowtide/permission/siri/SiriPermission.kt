package dev.lowtide.permission.siri

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Siri permission, as the app asks for it.
 *
 * iOS: `INPreferences.siriAuthorizationStatus()`, asked with `requestSiriAuthorization`.
 * `authorized` reads [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. The app declares
 * `NSSiriUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * The app must also enable the Siri capability in Xcode, which adds the entitlement
 * `com.apple.developer.siri` to its signature. Without the entitlement Intents cannot be asked for
 * Siri: the request fails without showing a prompt, and the status keeps reading whatever the OS
 * reports — `notDetermined` forever, which no prompt can ever leave.
 *
 * Android: the platform has no Siri, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object SiriPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = siriHandler()
}

/**
 * The platform implementation of [SiriPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun siriHandler(): PermissionHandler
