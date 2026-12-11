package dev.lowtide.permission.safety

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Crash Detection mapping, without a crash detection manager. */
class SafetyPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        crashDetectionStatusOf(STATUS_NOT_DETERMINED),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        crashDetectionStatusOf(STATUS_DENIED),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        crashDetectionStatusOf(STATUS_AUTHORIZED),
    )

    @Test
    fun an_unknown_status_is_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        crashDetectionStatusOf(99L),
    )
}
