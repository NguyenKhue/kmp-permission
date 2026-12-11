package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The process-outgoing-calls permission, as the app asks for it.
 *
 * Android: `android.permission.PROCESS_OUTGOING_CALLS`, for seeing and redirecting an outgoing call
 * through the `ACTION_NEW_OUTGOING_CALL` broadcast. It is deprecated since API 29 — an app should
 * implement a `CallRedirectionService` instead — and it is one of Play's *hard-restricted*
 * permissions: Google Play installs it only for an app that is the device's default dialer (the
 * call-log handler policy), and an install that is not allowlisted is refused by the system with
 * no dialog. This library cannot tell that refusal from the user dismissing a prompt, so the status
 * stays [dev.lowtide.permission.PermissionStatus.NotDetermined] and every request returns at once
 * with no dialog (measured on an API 37 emulator with `adb install --restrict-permissions`).
 *
 * iOS: there is no process-outgoing-calls permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.PROCESS_OUTGOING_CALLS" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object ProcessOutgoingCallsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = processOutgoingCallsHandler()
}

/**
 * The platform implementation of [ProcessOutgoingCallsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun processOutgoingCallsHandler(): PermissionHandler
