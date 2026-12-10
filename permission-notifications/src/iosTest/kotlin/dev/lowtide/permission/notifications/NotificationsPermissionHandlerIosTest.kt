package dev.lowtide.permission.notifications

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional

/** The notification-center mapping and the prompt rule of the notifications handler. */
class NotificationsPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        notificationsStatusOf(UNAuthorizationStatusNotDetermined),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        notificationsStatusOf(UNAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        notificationsStatusOf(UNAuthorizationStatusAuthorized),
    )

    @Test
    fun provisional_is_limited() = assertEquals(
        PermissionStatus.Limited(LimitedReason.ProvisionalNotifications),
        notificationsStatusOf(UNAuthorizationStatusProvisional),
    )

    @Test
    fun ephemeral_is_limited() = assertEquals(
        PermissionStatus.Limited(LimitedReason.ProvisionalNotifications),
        notificationsStatusOf(UNAuthorizationStatusEphemeral),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        notificationsStatusOf(99L),
    )

    @Test
    fun notifications_can_prompt_from_provisional() {
        val handler = NotificationsIosHandler()

        // Provisional means the app posts quietly but no prompt has shown: the full prompt can
        // still upgrade it, while a decided status has nothing left to ask.
        assertTrue(handler.canPrompt(PermissionStatus.Limited(LimitedReason.ProvisionalNotifications)))
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
    }
}
