package dev.lowtide.permission.bluetooth

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Bluetooth advertise permission, as the app asks for it.
 *
 * Android: `BLUETOOTH_ADVERTISE` from API 31, for advertising as a BLE peripheral. Below API 31
 * advertising is part of the location-gated Bluetooth access and the permission does not exist, so
 * the status is [dev.lowtide.permission.PermissionStatus.Granted] and the request asks for nothing.
 * A device without the Bluetooth feature (`FEATURE_BLUETOOTH`) cannot advertise at all, so there
 * the status is [dev.lowtide.permission.PermissionStatus.Unavailable] on every API level.
 *
 * iOS: the same `CBManager.authorization` as [BluetoothPermission]. CoreBluetooth reports one
 * authorization for scanning, connecting and advertising, so this object shares that handler. The
 * app declares `NSBluetoothAlwaysUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.BLUETOOTH_ADVERTISE" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object BluetoothAdvertisePermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = bluetoothAdvertiseHandler()
}

/**
 * The platform implementation of [BluetoothAdvertisePermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun bluetoothAdvertiseHandler(): PermissionHandler
