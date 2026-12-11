package dev.lowtide.permission.ranging

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.Permission
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RangingPermissionsHandlerTest {

    private lateinit var application: Application

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    @Test
    fun uwb_asks_nothing_below_31() {
        assertEquals(
            emptyList(),
            handlerOf(UwbRangingPermission).requestedPermissions(application, 30),
        )
        assertFalse(uwbRangingAvailable(sdkInt = 30, hasUwbFeature = true))
    }

    @Test
    fun uwb_requests_uwb_ranging_on_31() {
        assertEquals(
            listOf(Manifest.permission.UWB_RANGING),
            handlerOf(UwbRangingPermission).requestedPermissions(application, 31),
        )
        assertTrue(uwbRangingAvailable(sdkInt = 31, hasUwbFeature = true))
    }

    @Test
    fun uwb_without_the_radio_is_unavailable() {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_UWB, false)

        assertFalse(handlerOf(UwbRangingPermission).isAvailable(application))

        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_UWB, true)

        assertTrue(handlerOf(UwbRangingPermission).isAvailable(application))
        assertFalse(uwbRangingAvailable(sdkInt = 31, hasUwbFeature = false))
    }

    @Test
    fun ranging_below_36_is_unavailable() {
        assertEquals(
            emptyList(),
            handlerOf(RangingPermission).requestedPermissions(application, 35),
        )
        assertFalse(rangingAvailable(35))
        assertFalse(handlerOf(RangingPermission).isAvailable(application))
    }

    @Test
    fun ranging_requests_ranging_on_36() {
        assertEquals(
            listOf(Manifest.permission.RANGING),
            handlerOf(RangingPermission).requestedPermissions(application, 36),
        )
        assertTrue(rangingAvailable(36))
    }

    @Test
    fun every_flag_key_is_distinct() {
        val flagKeys = listOf(UwbRangingPermission, RangingPermission)
            .map { handlerOf(it).flagKey }

        assertEquals(flagKeys.size, flagKeys.toSet().size)
    }

    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler
}
