package dev.lowtide.permission.alarm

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
class AlarmPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = AlarmPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun android_is_granted() {
        // Android has no runtime permission for alarms: exact alarms are special access, not a
        // dialog.
        assertEquals(emptyList(), handler.requestedPermissions(application, 35))
        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }
}
