package dev.lowtide.permission.localnetwork

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Local Network probe mapping, without a network. */
class LocalNetworkPermissionHandlerIosTest {

    @Test
    fun granted_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        localNetworkStatusOf(LocalNetworkOutcome.Granted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        localNetworkStatusOf(LocalNetworkOutcome.Denied),
    )

    @Test
    fun inconclusive_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        localNetworkStatusOf(LocalNetworkOutcome.Inconclusive),
    )
}
