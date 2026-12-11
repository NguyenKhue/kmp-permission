package dev.lowtide.permission.storage

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WriteExternalStoragePermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = WriteExternalStoragePermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_write_external_storage_on_28() {
        assertEquals(
            listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
            handler.requestedPermissions(application, 28),
        )
        assertEquals(
            PermissionStatus.Granted,
            writeExternalStorageGrantedStatus(sdkInt = 28, granted = true),
        )
    }

    @Test
    fun asks_nothing_and_is_granted_on_29() {
        assertEquals(emptyList(), handler.requestedPermissions(application, 29))
        assertEquals(
            PermissionStatus.Granted,
            writeExternalStorageGrantedStatus(sdkInt = 29, granted = false),
        )
    }
}
