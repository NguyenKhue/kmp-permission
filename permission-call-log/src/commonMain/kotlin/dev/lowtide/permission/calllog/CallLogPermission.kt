package dev.lowtide.permission.calllog

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The call-log permission, as the app asks for it.
 *
 * Android: `android.permission.READ_CALL_LOG`. It has no hardware check — the call log is data the
 * platform keeps — so its status never reads [dev.lowtide.permission.PermissionStatus.Unavailable].
 * It is one of Play's *hard-restricted* permissions:
 * Google Play installs it only for an app that is the device's default dialer (the call-log
 * handler policy), and an install that is not allowlisted is refused by the system with no
 * dialog. This library cannot tell that refusal from the user dismissing a prompt, so the status
 * reads [dev.lowtide.permission.PermissionStatus.NotDetermined] after the first ask and [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] after a later one — a
 * refusal the user really made reads the same way.
 *
 * iOS: there is no call-log permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.READ_CALL_LOG" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object CallLogPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = callLogHandler()
}

/**
 * The platform implementation of [CallLogPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun callLogHandler(): PermissionHandler
