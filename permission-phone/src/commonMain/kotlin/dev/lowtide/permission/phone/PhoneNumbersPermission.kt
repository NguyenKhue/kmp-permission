package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The phone numbers permission, as the app asks for it.
 *
 * Android: `android.permission.READ_PHONE_NUMBERS` from API 26, for reading the device's own phone
 * number. Below API 26 the permission does not exist, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and the request asks for nothing.
 *
 * iOS: there is no phone-numbers permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.READ_PHONE_NUMBERS" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object PhoneNumbersPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = phoneNumbersHandler()
}

/**
 * The platform implementation of [PhoneNumbersPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun phoneNumbersHandler(): PermissionHandler
