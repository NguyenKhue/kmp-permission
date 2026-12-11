package dev.lowtide.permission.calllog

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
class CallLogPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = CallLogPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_read_call_log() {
        assertEquals(
            listOf(Manifest.permission.READ_CALL_LOG),
            handler.requestedPermissions(application, 35),
        )
    }
}
