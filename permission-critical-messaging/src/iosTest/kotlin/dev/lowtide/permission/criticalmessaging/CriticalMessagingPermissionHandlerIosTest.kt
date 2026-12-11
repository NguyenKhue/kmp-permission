package dev.lowtide.permission.criticalmessaging

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The raw-code mapping of the Messages bridge, without messaging a real recipient. */
class CriticalMessagingPermissionHandlerIosTest {

    @Test
    fun unavailable_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        criticalMessagingStatusOf(-1),
    )

    @Test
    fun undecided_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        criticalMessagingStatusOf(0),
    )

    @Test
    fun any_denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        criticalMessagingStatusOf(1),
    )

    @Test
    fun all_approved_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        criticalMessagingStatusOf(2),
    )

    @Test
    fun unknown_bridge_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        criticalMessagingStatusOf(3),
    )

    @Test
    fun arbitrary_positive_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        criticalMessagingStatusOf(99),
    )
}
