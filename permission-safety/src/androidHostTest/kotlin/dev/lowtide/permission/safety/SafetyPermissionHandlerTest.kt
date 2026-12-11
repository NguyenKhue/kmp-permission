package dev.lowtide.permission.safety

import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SafetyPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = CrashDetectionPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun android_has_no_crash_detection_permission() {
        assertEquals(emptyList(), handler.requestedPermissions(application, 35))
        assertFalse(handler.isAvailable(application))
        assertNull(handler.grantedStatus(application))
    }
}
