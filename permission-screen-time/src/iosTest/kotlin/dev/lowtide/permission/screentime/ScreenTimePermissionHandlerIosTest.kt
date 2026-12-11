package dev.lowtide.permission.screentime

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The raw-code mapping of the FamilyControls bridge, without opening Screen Time settings. */
class ScreenTimePermissionHandlerIosTest {

    @Test
    fun unavailable_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        screenTimeStatusOf(-1),
    )

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        screenTimeStatusOf(0),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        screenTimeStatusOf(1),
    )

    @Test
    fun approved_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        screenTimeStatusOf(2),
    )

    @Test
    fun approved_with_data_access_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        screenTimeStatusOf(3),
    )

    @Test
    fun unknown_bridge_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        screenTimeStatusOf(4),
    )

    @Test
    fun arbitrary_positive_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        screenTimeStatusOf(99),
    )
}
