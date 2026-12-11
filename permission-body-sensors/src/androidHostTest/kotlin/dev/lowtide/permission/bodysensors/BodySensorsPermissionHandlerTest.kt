package dev.lowtide.permission.bodysensors

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BodySensorsPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = BodySensorsPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_body_sensors() {
        assertEquals(
            listOf(Manifest.permission.BODY_SENSORS),
            handler.requestedPermissions(application, 35),
        )
    }

    @Test
    fun body_sensors_uses_heart_rate_on_36_target_36() {
        assertEquals(
            "android.permission.health.READ_HEART_RATE",
            bodySensorsPermission(sdkInt = 36, targetSdk = 36),
        )
    }

    @Test
    fun body_sensors_uses_body_sensors_on_35() {
        assertEquals(
            Manifest.permission.BODY_SENSORS,
            bodySensorsPermission(sdkInt = 35, targetSdk = 35),
        )
        // A newer OS alone does not move an app that still targets 35.
        assertEquals(
            Manifest.permission.BODY_SENSORS,
            bodySensorsPermission(sdkInt = 36, targetSdk = 35),
        )
    }

    @Test
    fun background_uses_body_sensors_on_32() {
        assertEquals(
            Manifest.permission.BODY_SENSORS,
            bodySensorsBackgroundPermission(sdkInt = 32, targetSdk = 36),
        )
    }

    @Test
    fun background_uses_body_sensors_background_on_33() {
        assertEquals(
            Manifest.permission.BODY_SENSORS_BACKGROUND,
            bodySensorsBackgroundPermission(sdkInt = 33, targetSdk = 35),
        )
        // A newer OS alone does not move an app that still targets 35.
        assertEquals(
            Manifest.permission.BODY_SENSORS_BACKGROUND,
            bodySensorsBackgroundPermission(sdkInt = 36, targetSdk = 35),
        )
    }

    @Test
    fun background_uses_health_permission_on_36_target_36() {
        assertEquals(
            "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND",
            bodySensorsBackgroundPermission(sdkInt = 36, targetSdk = 36),
        )
    }

    @Test
    fun background_requires_body_sensors_first() {
        assertEquals(
            BodySensorsPermission,
            (BodySensorsBackgroundPermission.handler as AndroidPermissionHandler).prerequisite,
        )
    }

    @Test
    fun every_flag_key_is_distinct() {
        val flagKeys = listOf(BodySensorsPermission, BodySensorsBackgroundPermission)
            .map { (it.handler as AndroidPermissionHandler).flagKey }

        assertEquals(flagKeys.size, flagKeys.toSet().size)
    }
}
