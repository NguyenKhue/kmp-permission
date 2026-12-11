package dev.lowtide.permission.sms

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The read-SMS permission, as the app asks for it.
 *
 * Android: `android.permission.READ_SMS`. It is one of Play's *hard-restricted* permissions:
 * Google Play installs it only for an app that is the device's default SMS handler, and an install
 * that is not allowlisted is refused by the system with no dialog. This library cannot tell that
 * refusal from the user dismissing a prompt, so the status stays
 * [dev.lowtide.permission.PermissionStatus.NotDetermined] and every request returns at once with no
 * dialog (measured on an API 37 emulator with `adb install --restrict-permissions`). It is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] on a device with no telephony feature
 * (`FEATURE_TELEPHONY`).
 *
 * iOS: there is no SMS permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.READ_SMS" />` itself; a missing declaration
 * makes `PermissionController.request` throw.
 */
public object ReadSmsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = readSmsHandler()
}

/**
 * The platform implementation of [ReadSmsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun readSmsHandler(): PermissionHandler
