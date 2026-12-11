package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The accept-handover permission, as the app asks for it.
 *
 * Android: `android.permission.ACCEPT_HANDOVER` from API 28, for the receiving side of a call
 * handover — an app continuing a call that started in another app (a video app taking over a
 * mobile-network voice call, for example). Below API 28 the permission does not exist, so the
 * status is [dev.lowtide.permission.PermissionStatus.Unavailable] and the request asks for
 * nothing.
 *
 * iOS: there is no accept-handover permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown. CallKit
 * hands a call to the app through the system UI instead.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.ACCEPT_HANDOVER" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object AcceptHandoverPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = acceptHandoverHandler()
}

/**
 * The platform implementation of [AcceptHandoverPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun acceptHandoverHandler(): PermissionHandler
