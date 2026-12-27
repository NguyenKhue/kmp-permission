package dev.lowtide.permission.notifications

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.provider.Settings
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationsPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler
    private lateinit var notificationManager: NotificationManager

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = NotificationsPermission.handler as AndroidPermissionHandler
        notificationManager = application.getSystemService(NotificationManager::class.java)
    }

    @Test
    fun requests_post_notifications_on_33() {
        assertEquals(
            listOf(Manifest.permission.POST_NOTIFICATIONS),
            handler.requestedPermissions(application, 33),
        )
    }

    @Test
    fun no_runtime_dialog_below_33() {
        assertEquals(emptyList<String>(), handler.requestedPermissions(application, 32))
    }

    @Test
    fun enabled_is_granted() {
        shadowOf(notificationManager).setNotificationsEnabled(true)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun notifications_off_in_settings_is_not_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(notificationManager).setNotificationsEnabled(false)

        assertNull(handler.grantedStatus(application))
    }

    @Test
    fun settings_open_at_the_notifications_of_this_app() {
        val page = assertNotNull(handler.settingsIntent(application))

        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, page.action)
        assertEquals(application.packageName, page.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }
}
