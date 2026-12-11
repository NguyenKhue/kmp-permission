package dev.lowtide.permission.cellularplan

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.CoreTelephony.CTCellularPlanStatusAuthorization.CTCellularPlanStatusAuthorizationAuthorized
import platform.CoreTelephony.CTCellularPlanStatusAuthorization.CTCellularPlanStatusAuthorizationNotAuthorized
import platform.CoreTelephony.CTCellularPlanStatusAuthorization.CTCellularPlanStatusAuthorizationNotSupported
import platform.CoreTelephony.CTCellularPlanStatusAuthorization.CTCellularPlanStatusAuthorizationRestricted

/** The cellular-plan mapping, without a phone line. */
class CellularPlanPermissionHandlerIosTest {

    @Test
    fun not_authorized_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        cellularPlanStatusOf(CTCellularPlanStatusAuthorizationNotAuthorized),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        cellularPlanStatusOf(CTCellularPlanStatusAuthorizationAuthorized),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        cellularPlanStatusOf(CTCellularPlanStatusAuthorizationRestricted),
    )

    @Test
    fun not_supported_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        cellularPlanStatusOf(CTCellularPlanStatusAuthorizationNotSupported),
    )
}
