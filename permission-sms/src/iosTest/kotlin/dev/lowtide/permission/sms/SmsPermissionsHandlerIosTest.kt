package dev.lowtide.permission.sms

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * Every SMS permission on iOS: no framework, no purpose string, no prompt.
 *
 * `Unavailable` also keeps the controller's default `canPrompt` false, so a request on iOS returns
 * at once instead of waiting for a prompt that cannot appear.
 */
class SmsPermissionsHandlerIosTest {

    @Test
    fun every_permission_reads_unavailable() = runTest {
        val handlers = listOf(
            SendSmsPermission,
            ReadSmsPermission,
            ReceiveSmsPermission,
        ).map { it.handler as IosPermissionHandler }

        handlers.forEach { handler ->
            assertEquals(emptyList(), handler.usageDescriptionKeys)
            assertEquals(PermissionStatus.Unavailable, handler.status())
        }
    }
}
