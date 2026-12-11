package dev.lowtide.permission.alarm

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The raw-code mapping of the AlarmKit bridge, without asking AlarmKit anything. */
class AlarmPermissionHandlerIosTest {

    @Test
    fun unavailable_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        alarmStatusOf(-1),
    )

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        alarmStatusOf(0),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        alarmStatusOf(1),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        alarmStatusOf(2),
    )

    @Test
    fun unknown_bridge_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        alarmStatusOf(3),
    )

    @Test
    fun negative_beyond_unavailable_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        alarmStatusOf(-2),
    )
}
