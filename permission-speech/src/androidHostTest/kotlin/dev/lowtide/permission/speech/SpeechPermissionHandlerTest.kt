package dev.lowtide.permission.speech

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
class SpeechPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = SpeechPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun android_is_granted() {
        // Android has no speech permission: recognition is gated by the microphone alone.
        assertEquals(emptyList(), handler.requestedPermissions(application, 35))
        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }
}
