package dev.lowtide.permission.bluetooth

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.CoreBluetooth.CBManagerAuthorizationAllowedAlways
import platform.CoreBluetooth.CBManagerAuthorizationDenied
import platform.CoreBluetooth.CBManagerAuthorizationNotDetermined
import platform.CoreBluetooth.CBManagerAuthorizationRestricted

/** The CoreBluetooth mapping of the bluetooth handler, without a radio. */
class BluetoothPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        bluetoothStatusOf(CBManagerAuthorizationNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        bluetoothStatusOf(CBManagerAuthorizationRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        bluetoothStatusOf(CBManagerAuthorizationDenied),
    )

    @Test
    fun allowed_always_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        bluetoothStatusOf(CBManagerAuthorizationAllowedAlways),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        bluetoothStatusOf(99L),
    )
}
