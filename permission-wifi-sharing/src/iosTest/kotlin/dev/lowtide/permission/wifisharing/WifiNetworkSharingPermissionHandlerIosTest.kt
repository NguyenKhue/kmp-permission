package dev.lowtide.permission.wifisharing

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The one status this module can answer.
 *
 * The test pins the documented limitation: WiFiInfrastructure has no authorization getter, so the
 * iOS handler must not invent a status.
 */
class WifiNetworkSharingPermissionHandlerIosTest {

    @Test
    fun wifi_sharing_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        wifiSharingStatus(),
    )
}
