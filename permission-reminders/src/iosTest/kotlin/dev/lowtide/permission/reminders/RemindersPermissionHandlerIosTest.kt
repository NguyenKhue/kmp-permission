package dev.lowtide.permission.reminders

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.EventKit.EKAuthorizationStatusDenied
import platform.EventKit.EKAuthorizationStatusFullAccess
import platform.EventKit.EKAuthorizationStatusNotDetermined
import platform.EventKit.EKAuthorizationStatusRestricted
import platform.EventKit.EKAuthorizationStatusWriteOnly

/** The EventKit mapping of the reminders handler, without an event store. */
class RemindersPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        remindersStatusOf(EKAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        remindersStatusOf(EKAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        remindersStatusOf(EKAuthorizationStatusDenied),
    )

    @Test
    fun full_access_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        remindersStatusOf(EKAuthorizationStatusFullAccess),
    )

    @Test
    fun write_only_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        remindersStatusOf(EKAuthorizationStatusWriteOnly),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        remindersStatusOf(99L),
    )
}
