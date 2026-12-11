package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The SIP permission, as the app asks for it.
 *
 * Android: `android.permission.USE_SIP`, for using the platform's SIP service. The permission
 * exists on every supported API level and describes a service rather than a radio, so its status
 * never reads [dev.lowtide.permission.PermissionStatus.Unavailable]; whether a device offers SIP is
 * the app's own `FEATURE_SIP` check. The platform's SIP API (`android.net.sip`) is deprecated —
 * since API 31 its classes are marked deprecated — so a new app should prefer a third-party SIP
 * stack and declare this permission only for a legacy one.
 *
 * iOS: there is no SIP permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare `<uses-permission android:name="android.permission.USE_SIP" />`
 * itself; a missing declaration makes `PermissionController.request` throw.
 */
public object UseSipPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = useSipHandler()
}

/**
 * The platform implementation of [UseSipPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun useSipHandler(): PermissionHandler
