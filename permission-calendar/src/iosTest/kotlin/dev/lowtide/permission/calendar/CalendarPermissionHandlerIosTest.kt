package dev.lowtide.permission.calendar

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.EventKit.EKAuthorizationStatusDenied
import platform.EventKit.EKAuthorizationStatusFullAccess
import platform.EventKit.EKAuthorizationStatusNotDetermined
import platform.EventKit.EKAuthorizationStatusRestricted
import platform.EventKit.EKAuthorizationStatusWriteOnly

/** The EventKit mapping and the prompt rule of the calendar handler, without an event store. */
class CalendarPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        calendarStatusOf(EKAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        calendarStatusOf(EKAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        calendarStatusOf(EKAuthorizationStatusDenied),
    )

    @Test
    fun full_access_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        calendarStatusOf(EKAuthorizationStatusFullAccess),
    )

    @Test
    fun write_only_reads_limited_write_only() = assertEquals(
        PermissionStatus.Limited(LimitedReason.WriteOnlyCalendar),
        calendarStatusOf(EKAuthorizationStatusWriteOnly),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        calendarStatusOf(99L),
    )

    @Test
    fun can_prompt_write_only() {
        val handler = CalendarIosHandler()

        // Not determined still has the first prompt; write-only can be upgraded to full access.
        assertTrue(handler.canPrompt(PermissionStatus.NotDetermined))
        assertTrue(handler.canPrompt(PermissionStatus.Limited(LimitedReason.WriteOnlyCalendar)))
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
    }
}
