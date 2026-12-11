package dev.lowtide.permission.health

import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HealthPermissionHandlerTest {

    private lateinit var application: Application

    private val sample: HealthPermission = HealthPermission(
        read = setOf(HealthDataType.Steps, HealthDataType.HeartRate),
        write = setOf(HealthDataType.Steps),
    )

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    private fun handlerOf(permission: HealthPermission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler

    @Test
    fun requested_permissions_are_the_sorted_read_and_write_names() {
        assertEquals(
            listOf(
                "android.permission.health.READ_HEART_RATE",
                "android.permission.health.READ_STEPS",
                "android.permission.health.WRITE_STEPS",
            ),
            handlerOf(sample).requestedPermissions(application, 35),
        )
    }

    @Test
    fun every_requested_name_is_a_health_connect_permission() {
        handlerOf(sample).requestedPermissions(application, 35).forEach { permission ->
            assertTrue(permission.startsWith("android.permission.health."), permission)
        }
    }

    @Test
    fun flag_key_is_identical_for_the_same_sets_in_another_order() {
        val orderedDifferently = HealthPermission(
            read = linkedSetOf(HealthDataType.HeartRate, HealthDataType.Steps),
            write = linkedSetOf(HealthDataType.Steps),
        )

        assertEquals(handlerOf(sample).flagKey, handlerOf(orderedDifferently).flagKey)
    }

    @Test
    fun health_is_unavailable_below_api_34() {
        assertFalse(healthAvailable(33))
        assertTrue(healthAvailable(34))
        // The handler reads the running SDK, which this test runs at 35.
        assertTrue(handlerOf(sample).isAvailable(application))
    }

    @Test
    fun an_empty_permission_is_a_programming_error() {
        assertFailsWith<IllegalArgumentException> {
            HealthPermission(read = emptySet(), write = emptySet())
        }
    }

    @Test
    fun equality_is_by_value() {
        val same = HealthPermission(
            read = setOf(HealthDataType.HeartRate, HealthDataType.Steps),
            write = setOf(HealthDataType.Steps),
        )
        val otherWrite = HealthPermission(
            read = setOf(HealthDataType.Steps, HealthDataType.HeartRate),
            write = setOf(HealthDataType.HeartRate),
        )

        assertEquals(sample, same)
        assertEquals(sample.hashCode(), same.hashCode())
        assertNotEquals(sample, otherWrite)
    }

    @Test
    fun a_grant_of_some_types_reads_limited() {
        assertEquals(
            PermissionStatus.Limited(LimitedReason.PartialHealthData),
            healthGrantedStatus(granted = 1, requested = 3),
        )
        assertEquals(PermissionStatus.Granted, healthGrantedStatus(granted = 3, requested = 3))
        assertNull(healthGrantedStatus(granted = 0, requested = 3))
    }

    @Test
    fun background_and_history_ask_for_their_health_connect_permissions() {
        val background = HealthBackgroundPermission.handler as AndroidPermissionHandler
        val history = HealthHistoryPermission.handler as AndroidPermissionHandler
        val backgroundName = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"
        val historyName = "android.permission.health.READ_HEALTH_DATA_HISTORY"

        assertEquals(listOf(backgroundName), background.requestedPermissions(application, 35))
        assertEquals(listOf(historyName), history.requestedPermissions(application, 35))
        assertTrue(background.isAvailable(application))
        assertTrue(history.isAvailable(application))
        assertTrue(backgroundName in api37HealthPermissions)
        assertTrue(historyName in api37HealthPermissions)
    }

    @Test
    fun every_health_data_type_uses_a_name_from_api_37() {
        HealthDataType.entries.forEach { type ->
            type.androidReadSuffix?.let { suffix ->
                assertTrue(
                    "android.permission.health.READ_$suffix" in api37HealthPermissions,
                    "$type asks for READ_$suffix, which API 37 does not have",
                )
            }
            type.androidWriteSuffix?.let { suffix ->
                assertTrue(
                    "android.permission.health.WRITE_$suffix" in api37HealthPermissions,
                    "$type asks for WRITE_$suffix, which API 37 does not have",
                )
            }
        }
    }

    @Test
    fun the_enum_covers_every_api_37_data_type() {
        val readNames = HealthDataType.entries
            .mapNotNull { it.androidReadSuffix }
            .map { "android.permission.health.READ_$it" }
            .toSet()
        val writeNames = HealthDataType.entries
            .mapNotNull { it.androidWriteSuffix }
            .map { "android.permission.health.WRITE_$it" }
            .toSet()
        val documentedReads = api37HealthPermissions
            .filter { it.contains(".READ_") }
            .filterNot { it.endsWith("READ_HEALTH_DATA_HISTORY") }
            .filterNot { it.endsWith("READ_HEALTH_DATA_IN_BACKGROUND") }
            .toSet()

        assertEquals(documentedReads, readNames)
        assertEquals(api37HealthPermissions.filter { it.contains(".WRITE_") }.toSet(), writeNames)
    }
}
