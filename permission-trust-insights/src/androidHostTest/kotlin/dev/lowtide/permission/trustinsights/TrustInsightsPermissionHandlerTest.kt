package dev.lowtide.permission.trustinsights

import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TrustInsightsPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = TrustInsightsPermission().handler as AndroidPermissionHandler
    }

    @Test
    fun android_is_unavailable() {
        // Android has no TrustInsights: there is no runtime permission and nothing to ask for.
        assertFalse(handler.isAvailable(application))
        assertEquals(emptyList(), handler.requestedPermissions(application, 35))
        assertEquals(null, handler.grantedStatus(application))
    }
}
