package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The phone state permission, as the app asks for it.
 *
 * Android: `android.permission.READ_PHONE_STATE`. It has no hardware check — the permission
 * describes the device's telephony state, and a tablet with no radio still lists it — so its
 * status never reads [dev.lowtide.permission.PermissionStatus.Unavailable].
 *
 * iOS: there is no phone-state permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.READ_PHONE_STATE" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object PhoneStatePermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = phoneStateHandler()
}

/**
 * The platform implementation of [PhoneStatePermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun phoneStateHandler(): PermissionHandler
