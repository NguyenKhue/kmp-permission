package dev.lowtide.permission.calllog

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The write-call-log permission, as the app asks for it.
 *
 * Android: `android.permission.WRITE_CALL_LOG`. It grants writing to the system call log (and,
 * per its platform definition, reading it too). It has no hardware check — the call log is data
 * the platform keeps — so its status never reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. It is one of Play's *hard-restricted*
 * permissions: Google Play installs it only for an app that is the device's default dialer (the
 * call-log handler policy), and an install that is not allowlisted is refused by the system with
 * no dialog. This library cannot tell that refusal from the user dismissing a prompt, so the
 * status stays [dev.lowtide.permission.PermissionStatus.NotDetermined] and every request returns
 * at once with no dialog (measured on an API 37 emulator with `adb install
 * --restrict-permissions`).
 *
 * iOS: there is no call-log permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.WRITE_CALL_LOG" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object WriteCallLogPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = writeCallLogHandler()
}

/**
 * The platform implementation of [WriteCallLogPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun writeCallLogHandler(): PermissionHandler
