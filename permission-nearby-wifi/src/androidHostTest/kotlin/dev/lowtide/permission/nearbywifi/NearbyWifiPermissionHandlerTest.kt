package dev.lowtide.permission.nearbywifi

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import dev.lowtide.permission.AndroidPermissionHandler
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
class NearbyWifiPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = NearbyWifiPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_nearby_wifi_devices() {
        assertEquals(
            listOf(Manifest.permission.NEARBY_WIFI_DEVICES),
            handler.requestedPermissions(application, 35),
        )
    }

    @Test
    fun nearby_wifi_uses_fine_location_on_32() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_FINE_LOCATION),
            handler.requestedPermissions(application, 32),
        )
    }

    @Test
    fun no_wifi_is_unavailable() {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_WIFI, false)

        assertFalse(handler.isAvailable(application))
    }
}
