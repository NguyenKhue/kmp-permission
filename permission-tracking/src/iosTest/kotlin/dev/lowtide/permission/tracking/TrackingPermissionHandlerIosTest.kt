package dev.lowtide.permission.tracking

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusAuthorized
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusDenied
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusNotDetermined
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusRestricted

/** The AppTrackingTransparency mapping of the tracking handler, without a prompt. */
class TrackingPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        trackingStatusOf(ATTrackingManagerAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        trackingStatusOf(ATTrackingManagerAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        trackingStatusOf(ATTrackingManagerAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        trackingStatusOf(ATTrackingManagerAuthorizationStatusAuthorized),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        trackingStatusOf(99uL),
    )
}
