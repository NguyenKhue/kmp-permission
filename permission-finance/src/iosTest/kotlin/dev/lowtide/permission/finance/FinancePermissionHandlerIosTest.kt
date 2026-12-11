package dev.lowtide.permission.finance

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The raw-code mapping of the FinanceKit bridge, without touching a bank account. */
class FinancePermissionHandlerIosTest {

    @Test
    fun unavailable_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        financeStatusOf(-1),
    )

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        financeStatusOf(0),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        financeStatusOf(1),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        financeStatusOf(2),
    )

    @Test
    fun unknown_bridge_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        financeStatusOf(3),
    )

    @Test
    fun arbitrary_positive_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        financeStatusOf(42),
    )
}
