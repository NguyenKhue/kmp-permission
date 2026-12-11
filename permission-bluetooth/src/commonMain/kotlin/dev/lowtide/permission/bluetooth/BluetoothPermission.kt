package dev.lowtide.permission.bluetooth

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Bluetooth permission, as the app asks for it.
 *
 * Android: on API 31 it asks for `BLUETOOTH_SCAN` and `BLUETOOTH_CONNECT`; below API 31 the system
 * gates Bluetooth with `ACCESS_FINE_LOCATION`, so that is what it asks for instead. An app that
 * only connects to devices need not declare `BLUETOOTH_SCAN`: at least one of the API 31+ pair is
 * required, the other is asked only when declared, and every declared one must be granted for
 * [dev.lowtide.permission.PermissionStatus.Granted]. The status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] when the device has no Bluetooth radio.
 *
 * iOS: `CBManager.authorization`. `allowedAlways` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; `restricted` and `denied` read the matching
 * statuses. It never reads [dev.lowtide.permission.PermissionStatus.Unavailable]: a powered-off or
 * unsupported radio is not an authorization answer, and the prompt only exists while authorization
 * is undetermined. The app declares `NSBluetoothAlwaysUsageDescription` in its `Info.plist`; a
 * missing key makes `PermissionController.request` throw.
 *
 * On Android the app must declare the `<uses-permission>` entries itself; a missing required one
 * makes `PermissionController.request` throw.
 */
public object BluetoothPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = bluetoothHandler()
}

/**
 * The platform implementation of [BluetoothPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun bluetoothHandler(): PermissionHandler
