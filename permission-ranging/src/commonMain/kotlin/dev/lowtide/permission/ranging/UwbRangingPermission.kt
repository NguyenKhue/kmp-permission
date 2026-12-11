package dev.lowtide.permission.ranging

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The ultra-wideband ranging permission, as the app asks for it.
 *
 * Android: `android.permission.UWB_RANGING` from API 31, for ranging against nearby UWB devices.
 * The permission is only meaningful on a device with the UWB radio: below API 31, or when the
 * device does not report `FEATURE_UWB`, the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and the request asks for nothing.
 *
 * iOS: there is no status API for Nearby Interaction and no prompt of its own — a ranging session
 * needs the other device's `NIDiscoveryToken`, and the user consent comes from that exchange — so
 * the status is [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.UWB_RANGING" />` itself; a missing declaration
 * makes `PermissionController.request` throw.
 */
public object UwbRangingPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = uwbRangingHandler()
}

/**
 * The platform implementation of [UwbRangingPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun uwbRangingHandler(): PermissionHandler
