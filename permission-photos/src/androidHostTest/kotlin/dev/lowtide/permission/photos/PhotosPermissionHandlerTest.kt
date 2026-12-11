package dev.lowtide.permission.photos

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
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
}
