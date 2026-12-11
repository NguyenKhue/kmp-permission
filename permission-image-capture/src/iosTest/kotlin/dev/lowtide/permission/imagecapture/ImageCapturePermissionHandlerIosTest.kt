package dev.lowtide.permission.imagecapture

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.ImageCaptureCore.ICAuthorizationStatusAuthorized
import platform.ImageCaptureCore.ICAuthorizationStatusDenied
import platform.ImageCaptureCore.ICAuthorizationStatusNotDetermined
import platform.ImageCaptureCore.ICAuthorizationStatusRestricted

/** The Image Capture mapping, without a device browser. */
class ImageCapturePermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        imageCaptureStatusOf(ICAuthorizationStatusNotDetermined),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        imageCaptureStatusOf(ICAuthorizationStatusDenied),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        imageCaptureStatusOf(ICAuthorizationStatusRestricted),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        imageCaptureStatusOf(ICAuthorizationStatusAuthorized),
    )

    @Test
    fun an_unknown_status_is_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        imageCaptureStatusOf("ICAuthorizationStatusUnknown"),
    )

    @Test
    fun no_answer_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        imageCaptureStatusOf(null),
    )
}
