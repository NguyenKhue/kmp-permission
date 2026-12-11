package dev.lowtide.permission.medialibrary

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusAuthorized
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusDenied
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusNotDetermined
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusRestricted

/** The MediaPlayer mapping of the media library handler, without a music library. */
class MediaLibraryPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        mediaLibraryStatusOf(MPMediaLibraryAuthorizationStatusNotDetermined),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        mediaLibraryStatusOf(MPMediaLibraryAuthorizationStatusDenied),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        mediaLibraryStatusOf(MPMediaLibraryAuthorizationStatusRestricted),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        mediaLibraryStatusOf(MPMediaLibraryAuthorizationStatusAuthorized),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        mediaLibraryStatusOf(99L),
    )
}
