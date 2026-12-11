package dev.lowtide.permission.location

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreciseLocationPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    private val sample = PreciseLocationPermission(purposeKey = "precise_location")

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = sample.handler as AndroidPermissionHandler
    }

    @Test
    fun android_asks_for_the_same_foreground_location_pair() {
        assertEquals(
            listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
            handler.requestedPermissions(application, 35),
        )
    }

    @Test
    fun fine_accuracy_is_the_grant() {
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun coarse_only_is_the_limited_state_that_can_still_upgrade() {
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        shadowOf(application).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)

        assertEquals(
            PermissionStatus.Limited(LimitedReason.ApproximateLocation),
            handler.grantedStatus(application),
        )
    }

    @Test
    fun a_blank_purpose_key_is_a_programming_error() {
        assertFailsWith<IllegalArgumentException> {
            PreciseLocationPermission(purposeKey = " ")
        }
    }

    @Test
    fun equality_is_by_purpose_key() {
        val same = PreciseLocationPermission(purposeKey = "precise_location")
        val other = PreciseLocationPermission(purposeKey = "navigation")

        assertEquals(sample, same)
        assertEquals(sample.hashCode(), same.hashCode())
        assertNotEquals(sample, other)
    }
}
