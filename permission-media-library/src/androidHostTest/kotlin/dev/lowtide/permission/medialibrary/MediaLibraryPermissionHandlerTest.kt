package dev.lowtide.permission.medialibrary

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MediaLibraryPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = MediaLibraryPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_audio_on_33() {
        assertEquals(
            listOf(Manifest.permission.READ_MEDIA_AUDIO),
            handler.requestedPermissions(application, 33),
        )
    }

    @Test
    fun requests_storage_on_32() {
        assertEquals(
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            handler.requestedPermissions(application, 32),
        )
    }
}
