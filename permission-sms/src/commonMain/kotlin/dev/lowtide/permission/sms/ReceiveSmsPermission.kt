package dev.lowtide.permission.sms

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The receive-SMS permission, as the app asks for it.
 *
 * Android: `android.permission.RECEIVE_SMS`. It is one of Play's *hard-restricted* permissions:
 * Google Play installs it only for an app that is the device's default SMS handler, and an install
 * that is not allowlisted is refused by the system with no dialog. This library cannot tell that
 * refusal from the user dismissing a prompt, so the status reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined] after the first ask and
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] after a later one — a refusal the
 * user really made reads the same way. It is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] on a device with no telephony feature
 * (`FEATURE_TELEPHONY`).
 *
 * iOS: there is no SMS permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.RECEIVE_SMS" />` itself; a missing declaration
 * makes `PermissionController.request` throw.
 */
public object ReceiveSmsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = receiveSmsHandler()
}

/**
 * The platform implementation of [ReceiveSmsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun receiveSmsHandler(): PermissionHandler
