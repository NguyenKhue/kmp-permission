package dev.lowtide.permission.nearbywifi

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The nearby-Wi-Fi permission on iOS: no framework, no purpose string, no prompt. */
class NearbyWifiPermissionHandlerIosTest {

    @Test
    fun nearby_wifi_reads_unavailable() = runTest {
        val handler = NearbyWifiPermission.handler as IosPermissionHandler

        assertEquals(emptyList(), handler.usageDescriptionKeys)
        assertEquals(PermissionStatus.Unavailable, handler.status())
    }
}
