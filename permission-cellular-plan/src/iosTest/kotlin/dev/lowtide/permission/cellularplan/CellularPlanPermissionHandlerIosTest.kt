package dev.lowtide.permission.cellularplan

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The cellular-plan mapping, without a phone line. */
class CellularPlanPermissionHandlerIosTest {

    @Test
    fun not_authorized_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        cellularPlanStatusOf(0L),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        cellularPlanStatusOf(1L),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        cellularPlanStatusOf(2L),
    )

    @Test
    fun not_supported_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        cellularPlanStatusOf(3L),
    )
}
