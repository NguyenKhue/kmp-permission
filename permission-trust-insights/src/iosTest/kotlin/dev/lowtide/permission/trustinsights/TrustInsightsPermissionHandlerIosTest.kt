package dev.lowtide.permission.trustinsights

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The raw-code mapping of the TrustInsights bridge, without evaluating an insight. */
class TrustInsightsPermissionHandlerIosTest {

    @Test
    fun unavailable_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        trustInsightsStatusOf(-1),
    )

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        trustInsightsStatusOf(0),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        trustInsightsStatusOf(1),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        trustInsightsStatusOf(2),
    )

    @Test
    fun denied_requestable_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        trustInsightsStatusOf(3),
    )

    @Test
    fun unknown_bridge_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        trustInsightsStatusOf(4),
    )

    @Test
    fun arbitrary_positive_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        trustInsightsStatusOf(99),
    )
}
