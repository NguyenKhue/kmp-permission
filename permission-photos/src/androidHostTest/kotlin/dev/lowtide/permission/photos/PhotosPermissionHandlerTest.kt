package dev.lowtide.permission.photos

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PhotosPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = PhotosPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_media_on_34() {
        assertEquals(
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ),
            handler.requestedPermissions(application, 34),
        )
    }

    @Test
    fun requests_storage_on_32() {
        assertEquals(
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            handler.requestedPermissions(application, 32),
        )
    }

    @Test
    @Config(sdk = [34])
    fun user_selected_only_is_limited() {
        shadowOf(application).grantPermissions(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

        assertEquals(
            PermissionStatus.Limited(LimitedReason.SelectedPhotos),
            handler.grantedStatus(application),
        )
    }

    @Test
    fun images_only_declared_and_granted_is_granted() {
        // The declared set is passed directly: the production cache is process-wide and internal
        // to permission-core, so a test in this module cannot reset it.
        assertEquals(
            PermissionStatus.Granted,
            photosGrantedStatus(
                sdkInt = 34,
                declared = setOf(Manifest.permission.READ_MEDIA_IMAGES),
                granted = setOf(Manifest.permission.READ_MEDIA_IMAGES),
            ),
        )
    }

    @Test
    fun media_location_requires_photos_first() {
        assertEquals(PhotosPermission, handlerOf(MediaLocationPermission).prerequisite)
    }

    @Test
    fun media_location_requests_access_media_location_on_29() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_MEDIA_LOCATION),
            handlerOf(MediaLocationPermission).requestedPermissions(application, 29),
        )
    }

    @Test
    fun media_location_asks_nothing_on_28() {
        assertEquals(
            emptyList(),
            handlerOf(MediaLocationPermission).requestedPermissions(application, 28),
        )
    }

    @Test
    fun media_location_reads_the_photo_grant_on_28_and_its_own_on_29() {
        assertEquals(Manifest.permission.READ_EXTERNAL_STORAGE, mediaLocationPermission(28))
        assertEquals(Manifest.permission.ACCESS_MEDIA_LOCATION, mediaLocationPermission(29))
    }

    @Test
    fun add_only_asks_nothing_on_29_and_is_granted() {
        val addOnly = handlerOf(PhotosAddOnlyPermission)

        assertEquals(emptyList(), addOnly.requestedPermissions(application, 29))
        assertEquals(PermissionStatus.Granted, addOnly.grantedStatus(application))
    }

    @Test
    fun add_only_requests_write_external_storage_on_28() {
        assertEquals(
            listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
            handlerOf(PhotosAddOnlyPermission).requestedPermissions(application, 28),
        )
    }

    @Test
    fun every_flag_key_is_distinct() {
        val flagKeys = listOf(PhotosPermission, MediaLocationPermission, PhotosAddOnlyPermission)
            .map { handlerOf(it).flagKey }

        assertEquals(flagKeys.size, flagKeys.toSet().size)
    }

    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler
}
