package dev.lowtide.permission

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PermissionStatusTest {
    private val everyStatus: List<PermissionStatus> = listOf(
        PermissionStatus.NotDetermined, PermissionStatus.Granted, PermissionStatus.Denied,
        PermissionStatus.PermanentlyDenied, PermissionStatus.Restricted, PermissionStatus.Unavailable,
    ) + listOf(
        LimitedReason.ApproximateLocation, LimitedReason.ForegroundLocationOnly, LimitedReason.SelectedPhotos,
        LimitedReason.SelectedContacts, LimitedReason.WriteOnlyCalendar, LimitedReason.ProvisionalNotifications,
    ).map { PermissionStatus.Limited(it) }

    @Test fun only_granted_counts_as_granted() =
        assertEquals(listOf<PermissionStatus>(PermissionStatus.Granted), everyStatus.filter { it.isGranted })

    @Test fun limited_compares_by_reason() {
        assertEquals(PermissionStatus.Limited(LimitedReason.SelectedPhotos), PermissionStatus.Limited(LimitedReason.SelectedPhotos))
        assertNotEquals<PermissionStatus>(PermissionStatus.Limited(LimitedReason.SelectedPhotos), PermissionStatus.Limited(LimitedReason.ApproximateLocation))
    }
}
