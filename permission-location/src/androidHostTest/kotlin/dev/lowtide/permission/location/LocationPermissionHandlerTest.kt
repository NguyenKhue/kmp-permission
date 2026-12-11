package dev.lowtide.permission.location

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserManager
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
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
class LocationPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = LocationPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_fine_and_coarse() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            handler.requestedPermissions(application, 35),
        )
    }

    @Test
    fun fine_is_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun coarse_only_is_limited_even_when_fine_is_blocked() {
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        shadowOf(application).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)

        assertEquals(
            PermissionStatus.Limited(LimitedReason.ApproximateLocation),
            handler.grantedStatus(application),
        )
    }

    @Test
    fun no_location_feature_is_unavailable() {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_LOCATION, false)

        assertFalse(handler.isAvailable(application))
    }

    @Test
    fun share_location_restriction_is_restricted() {
        shadowOf(application.getSystemService(UserManager::class.java)).setUserRestriction(
            Process.myUserHandle(),
            UserManager.DISALLOW_SHARE_LOCATION,
            true,
        )

        assertTrue(handler.isRestricted(application))
    }
}
