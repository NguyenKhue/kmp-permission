package dev.lowtide.permission.ranging

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The generic ranging permission, as the app asks for it.
 *
 * Android: `android.permission.RANGING` from API 36, for ranging to nearby devices through the
 * generic ranging module rather than UWB alone. Below API 36 the permission does not exist, so the
 * status is [dev.lowtide.permission.PermissionStatus.Unavailable] and the request asks for nothing.
 * The permission is feature-flagged on the platform, so a build that does not enable it behaves
 * like an older OS: the app has to check what ranging APIs it actually gets.
 *
 * iOS: there is no status API or prompt for Nearby Interaction — a ranging session is authorized
 * through the other device's `NIDiscoveryToken` — so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare `<uses-permission android:name="android.permission.RANGING" />`
 * itself; a missing declaration makes `PermissionController.request` throw.
 */
public object RangingPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = rangingHandler()
}

/**
 * The platform implementation of [RangingPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun rangingHandler(): PermissionHandler
