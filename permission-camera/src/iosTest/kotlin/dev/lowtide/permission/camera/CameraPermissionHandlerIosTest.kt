package dev.lowtide.permission.camera

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVAuthorizationStatusRestricted

/** The AVFoundation mapping and the prompt rule of the camera handler, without a camera. */
class CameraPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        cameraStatusOf(AVAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        cameraStatusOf(AVAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        cameraStatusOf(AVAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        cameraStatusOf(AVAuthorizationStatusAuthorized),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        cameraStatusOf(99L),
    )

    @Test
    fun can_prompt_only_when_not_determined() {
        val handler = CameraIosHandler()

        assertTrue(handler.canPrompt(PermissionStatus.NotDetermined))
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
    }
}
