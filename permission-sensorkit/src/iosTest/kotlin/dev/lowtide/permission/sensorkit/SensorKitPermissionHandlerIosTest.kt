package dev.lowtide.permission.sensorkit

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.SensorKit.SRAuthorizationStatusAuthorized
import platform.SensorKit.SRAuthorizationStatusDenied
import platform.SensorKit.SRAuthorizationStatusNotDetermined

/** The SensorKit mapping, without a sensor reader. */
class SensorKitPermissionHandlerIosTest {

    @Test
    fun no_supported_sensor_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        sensorKitStatusOf(emptyList()),
    )

    @Test
    fun all_authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        sensorKitStatusOf(
            listOf(SRAuthorizationStatusAuthorized, SRAuthorizationStatusAuthorized),
        ),
    )

    @Test
    fun an_unanswered_sensor_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        sensorKitStatusOf(
            listOf(SRAuthorizationStatusAuthorized, SRAuthorizationStatusNotDetermined),
        ),
    )

    @Test
    fun a_refused_sensor_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        sensorKitStatusOf(
            listOf(SRAuthorizationStatusAuthorized, SRAuthorizationStatusDenied),
        ),
    )

    @Test
    fun every_sensor_refused_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        sensorKitStatusOf(listOf(SRAuthorizationStatusDenied, SRAuthorizationStatusDenied)),
    )

    @Test
    fun an_unknown_status_is_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        sensorKitStatusOf(listOf(99L)),
    )
}
