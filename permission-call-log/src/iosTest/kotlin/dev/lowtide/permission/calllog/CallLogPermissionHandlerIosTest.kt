package dev.lowtide.permission.calllog

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The call-log permission on iOS: no framework, no purpose string, no prompt. */
class CallLogPermissionHandlerIosTest {

    @Test
    fun call_log_reads_unavailable() = runTest {
        val handler = CallLogPermission.handler as IosPermissionHandler

        assertEquals(emptyList(), handler.usageDescriptionKeys)
        assertEquals(PermissionStatus.Unavailable, handler.status())
    }
}
