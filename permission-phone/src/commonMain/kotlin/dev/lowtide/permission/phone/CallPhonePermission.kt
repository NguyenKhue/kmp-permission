package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The call permission, as the app asks for it.
 *
 * Android: `android.permission.CALL_PHONE`, which lets the app place a call itself instead of
 * handing a number to the dialer. Its status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] when the device has no telephony feature
 * (`FEATURE_TELEPHONY`): no dialog can add a radio.
 *
 * iOS: there is no call permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown. An app that
 * dials on iOS opens a `tel:` URL instead.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.CALL_PHONE" />` itself; a missing declaration
 * makes `PermissionController.request` throw.
 */
public object CallPhonePermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = callPhoneHandler()
}

/**
 * The platform implementation of [CallPhonePermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun callPhoneHandler(): PermissionHandler
