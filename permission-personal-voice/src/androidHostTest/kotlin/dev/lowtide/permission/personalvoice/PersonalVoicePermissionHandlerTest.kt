package dev.lowtide.permission.personalvoice

import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionStatus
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
class PersonalVoicePermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = PersonalVoicePermission.handler as AndroidPermissionHandler
    }

    @Test
    fun android_has_no_personal_voice() {
        assertEquals(emptyList(), handler.requestedPermissions(application, 35))
        assertFalse(handler.isAvailable(application))
        assertNull(handler.grantedStatus(application))
    }
}
