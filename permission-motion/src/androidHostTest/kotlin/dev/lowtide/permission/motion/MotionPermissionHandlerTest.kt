package dev.lowtide.permission.motion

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
class MotionPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = MotionPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_activity_recognition_on_29() {
        assertEquals(
            listOf(Manifest.permission.ACTIVITY_RECOGNITION),
            handler.requestedPermissions(application, 29),
        )
    }

    @Test
    @Config(sdk = [28])
    fun below_29_is_granted() {
        // API 28 has no runtime gate for activity recognition, so there is nothing to ask and
        // nothing to deny.
        assertEquals(emptyList(), handler.requestedPermissions(application, 28))
        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }
}
