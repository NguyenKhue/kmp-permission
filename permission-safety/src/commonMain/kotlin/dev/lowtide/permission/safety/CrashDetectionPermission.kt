package dev.lowtide.permission.safety

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The crash detection permission, as the app asks for it.
 *
 * iOS 16+: `SACrashDetectionManager.authorizationStatus`, asked with
 * `requestAuthorizationWithCompletionHandler`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. A device that does
 * not support Crash Detection (`SACrashDetectionManager.isAvailable` is false), and any iOS
 * before 16, reads [dev.lowtide.permission.PermissionStatus.Unavailable]. Crash Detection has no
 * `Info.plist` key; the app must carry the `com.apple.developer.safetykit` entitlement, which
 * Apple grants by request, and without it the request fails without a prompt.
 *
 * Android: the platform has no crash detection access, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object CrashDetectionPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = crashDetectionHandler()
}

/**
 * The platform implementation of [CrashDetectionPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun crashDetectionHandler(): PermissionHandler
