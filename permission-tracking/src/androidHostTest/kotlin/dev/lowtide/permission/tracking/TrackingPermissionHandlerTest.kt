package dev.lowtide.permission.tracking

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
class TrackingPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = TrackingPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun android_is_granted() {
        // Android has no runtime tracking permission: AD_ID is declared, never asked.
        assertEquals(emptyList(), handler.requestedPermissions(application, 35))
        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }
}
