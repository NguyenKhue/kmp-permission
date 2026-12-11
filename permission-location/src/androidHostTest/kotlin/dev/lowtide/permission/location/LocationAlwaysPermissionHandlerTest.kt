package dev.lowtide.permission.location

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocationAlwaysPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = LocationAlwaysPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_background_on_29_plus() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
            handler.requestedPermissions(application, 29),
        )
        assertEquals(
            listOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
            handler.requestedPermissions(application, 35),
        )
    }

    @Test
    @Config(sdk = [28])
    fun requests_foreground_below_29() {
        // Before API 29 the foreground grant already covers background: ask for the same pair the
        // foreground permission asks for.
        assertEquals(
            listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            handler.requestedPermissions(application, 28),
        )
    }

    @Test
    fun background_granted_is_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_BACKGROUND_LOCATION)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun foreground_only_is_limited_foreground() {
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)

        assertEquals(
            PermissionStatus.Limited(LimitedReason.ForegroundLocationOnly),
            handler.grantedStatus(application),
        )
    }

    @Test
    fun prerequisite_is_location_permission() {
        assertEquals(LocationPermission, handler.prerequisite)
    }

    @Test
    fun flag_key_is_location_always() {
        assertEquals("location_always", handler.flagKey)
    }
}
