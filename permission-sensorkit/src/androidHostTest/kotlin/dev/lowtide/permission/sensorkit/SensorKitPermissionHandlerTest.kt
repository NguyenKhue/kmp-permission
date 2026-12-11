package dev.lowtide.permission.sensorkit

import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SensorKitPermissionHandlerTest {

    private lateinit var application: Application

    private val sample: SensorKitPermission = SensorKitPermission(
        setOf(SensorKitSensor.HeartRate, SensorKitSensor.Visits),
    )

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    private fun handlerOf(permission: SensorKitPermission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler

    @Test
    fun android_has_no_sensorkit() {
        assertEquals(emptyList(), handlerOf(sample).requestedPermissions(application, 35))
        assertFalse(handlerOf(sample).isAvailable(application))
        assertNull(handlerOf(sample).grantedStatus(application))
    }

    @Test
    fun an_empty_sensor_set_is_a_programming_error() {
        assertFailsWith<IllegalArgumentException> {
            SensorKitPermission(emptySet())
        }
    }

    @Test
    fun equality_is_by_sensor_set() {
        val same = SensorKitPermission(setOf(SensorKitSensor.Visits, SensorKitSensor.HeartRate))
        val other = SensorKitPermission(setOf(SensorKitSensor.HeartRate))

        assertEquals(sample, same)
        assertEquals(sample.hashCode(), same.hashCode())
        assertNotEquals(sample, other)
    }
}
