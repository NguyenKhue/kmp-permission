package dev.lowtide.permission.imagecapture

import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImageCapturePermissionHandlerTest {

    private lateinit var application: Application

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    private val contents: AndroidPermissionHandler =
        ImageCaptureContentsPermission.handler as AndroidPermissionHandler
    private val control: AndroidPermissionHandler =
        ImageCaptureControlPermission.handler as AndroidPermissionHandler

    @Test
    fun android_has_no_image_capture_access() {
        listOf(contents, control).forEach { handler ->
            assertEquals(emptyList(), handler.requestedPermissions(application, 35))
            assertFalse(handler.isAvailable(application))
            assertNull(handler.grantedStatus(application))
        }
    }

    @Test
    fun the_two_grants_keep_separate_asked_flags() {
        assertNotEquals(contents.flagKey, control.flagKey)
    }
}
