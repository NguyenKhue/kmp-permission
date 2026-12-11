package dev.lowtide.permission.sms

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.Permission
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SmsPermissionsHandlerTest {

    private lateinit var application: Application

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    @Test
    fun send_sms_requests_send_sms() {
        assertEquals(
            listOf(Manifest.permission.SEND_SMS),
            handlerOf(SendSmsPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun read_sms_requests_read_sms() {
        assertEquals(
            listOf(Manifest.permission.READ_SMS),
            handlerOf(ReadSmsPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun receive_sms_requests_receive_sms() {
        assertEquals(
            listOf(Manifest.permission.RECEIVE_SMS),
            handlerOf(ReceiveSmsPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun no_telephony_is_unavailable() {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_TELEPHONY, false)

        assertFalse(handlerOf(SendSmsPermission).isAvailable(application))
        assertFalse(handlerOf(ReadSmsPermission).isAvailable(application))
        assertFalse(handlerOf(ReceiveSmsPermission).isAvailable(application))
    }

    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler
}
