package dev.lowtide.permission.bodysensors

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The body-sensors permission on iOS: no framework, no purpose string, no prompt. */
class BodySensorsPermissionHandlerIosTest {

    @Test
    fun body_sensors_reads_unavailable() = runTest {
        val handler = BodySensorsPermission.handler as IosPermissionHandler

        assertEquals(emptyList(), handler.usageDescriptionKeys)
        assertEquals(PermissionStatus.Unavailable, handler.status())
    }
}
