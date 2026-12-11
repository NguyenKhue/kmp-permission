package dev.lowtide.permission.photos

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusDenied
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHAuthorizationStatusRestricted

/** The Photos mapping and the prompt rule of the photos handler, without a photo library. */
class PhotosPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        photosStatusOf(PHAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        photosStatusOf(PHAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        photosStatusOf(PHAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        photosStatusOf(PHAuthorizationStatusAuthorized),
    )

    @Test
    fun limited_reads_selected_photos() = assertEquals(
        PermissionStatus.Limited(LimitedReason.SelectedPhotos),
        photosStatusOf(PHAuthorizationStatusLimited),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        photosStatusOf(99L),
    )

    @Test
    fun can_prompt_only_when_not_determined() {
        val handler = PhotosIosHandler()

        assertTrue(handler.canPrompt(PermissionStatus.NotDetermined))
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
        assertFalse(handler.canPrompt(PermissionStatus.Limited(LimitedReason.SelectedPhotos)))
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
    }
}
