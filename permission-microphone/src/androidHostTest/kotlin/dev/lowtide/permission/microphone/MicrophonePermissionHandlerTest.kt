package dev.lowtide.permission.microphone

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserManager
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MicrophonePermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = MicrophonePermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_record_audio() {
        assertEquals(listOf(Manifest.permission.RECORD_AUDIO), handler.requestedPermissions(application, 35))
    }

    @Test
    fun granted_is_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.RECORD_AUDIO)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun no_microphone_is_unavailable() {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_MICROPHONE, false)

        assertFalse(handler.isAvailable(application))
    }

    @Test
    fun unmute_restriction_is_restricted() {
        shadowOf(application.getSystemService(UserManager::class.java)).setUserRestriction(
            Process.myUserHandle(),
            UserManager.DISALLOW_UNMUTE_MICROPHONE,
            true,
        )

        assertTrue(handler.isRestricted(application))
    }
}
