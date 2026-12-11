package dev.lowtide.permission.sms

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The read-cell-broadcasts permission, as the app asks for it.
 *
 * Android: `android.permission.READ_CELL_BROADCASTS`, for reading stored cell-broadcast messages
 * (emergency alerts and supplementary information). It is one of Play's *hard-restricted*
 * permissions: an install that the installer has not allowlisted is refused by the system with no
 * dialog. This library cannot tell that refusal from the user dismissing a prompt, so the status
 * stays [dev.lowtide.permission.PermissionStatus.NotDetermined] and every request returns at once
 * with no dialog (measured on an API 37 emulator with `adb install
 * --restrict-permissions`). It is [dev.lowtide.permission.PermissionStatus.Unavailable] on a device
 * with no telephony feature (`FEATURE_TELEPHONY`).
 *
 * The platform does not expose this permission as a `Manifest.permission` constant, so the handler
 * carries the string itself. The permission is `dangerous` and hard-restricted in the platform
 * manifest, which is why a normal Play install cannot hold it.
 *
 * iOS: there is no cell-broadcast permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.READ_CELL_BROADCASTS" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object ReadCellBroadcastsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = readCellBroadcastsHandler()
}

/**
 * The platform implementation of [ReadCellBroadcastsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun readCellBroadcastsHandler(): PermissionHandler
