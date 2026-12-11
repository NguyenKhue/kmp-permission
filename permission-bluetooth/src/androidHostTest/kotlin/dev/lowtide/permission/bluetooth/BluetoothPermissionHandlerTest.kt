package dev.lowtide.permission.bluetooth

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BluetoothPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = BluetoothPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_scan_connect_on_31() {
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT),
            handler.requestedPermissions(application, 31),
        )
    }

    @Test
    fun requests_fine_location_on_30() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_FINE_LOCATION),
            handler.requestedPermissions(application, 30),
        )
    }

    @Test
    fun connect_only_declared_is_enough() {
        // The declared set is passed directly: the production cache is process-wide and internal
        // to permission-core, so a test in this module cannot reset it.
        val connect = setOf(Manifest.permission.BLUETOOTH_CONNECT)

        assertEquals(emptyList(), bluetoothRequiredPermissions(connect))
        assertEquals(
            PermissionStatus.Granted,
            bluetoothGrantedStatus(declared = connect, granted = connect),
        )
    }

    @Test
    fun no_bluetooth_feature_is_unavailable() {
        shadowOf(application.packageManager)
            .setSystemFeature(PackageManager.FEATURE_BLUETOOTH, false)

        assertFalse(handler.isAvailable(application))
        assertFalse(handlerOf(BluetoothAdvertisePermission).isAvailable(application))
    }

    @Test
    fun advertise_requests_bluetooth_advertise_on_31() {
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_ADVERTISE),
            handlerOf(BluetoothAdvertisePermission).requestedPermissions(application, 31),
        )
    }

    @Test
    fun advertise_below_31_asks_nothing_and_is_granted() {
        val advertise = handlerOf(BluetoothAdvertisePermission)

        assertEquals(emptyList(), advertise.requestedPermissions(application, 30))
        assertEquals(
            PermissionStatus.Granted,
            bluetoothAdvertiseGrantedStatus(sdkInt = 30, granted = false),
        )
    }

    @Test
    fun every_flag_key_is_distinct() {
        val flagKeys = listOf(BluetoothPermission, BluetoothAdvertisePermission)
            .map { handlerOf(it).flagKey }

        assertEquals(flagKeys.size, flagKeys.toSet().size)
    }

    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler
}
