package dev.lowtide.permission.phone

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
class PhonePermissionsHandlerTest {

    private lateinit var application: Application

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    @Test
    fun phone_state_requests_read_phone_state() {
        assertEquals(
            listOf(Manifest.permission.READ_PHONE_STATE),
            handlerOf(PhoneStatePermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun phone_numbers_requests_read_phone_numbers() {
        assertEquals(
            listOf(Manifest.permission.READ_PHONE_NUMBERS),
            handlerOf(PhoneNumbersPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun call_phone_requests_call_phone() {
        assertEquals(
            listOf(Manifest.permission.CALL_PHONE),
            handlerOf(CallPhonePermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun answer_phone_calls_requests_answer_phone_calls() {
        assertEquals(
            listOf(Manifest.permission.ANSWER_PHONE_CALLS),
            handlerOf(AnswerPhoneCallsPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    @Config(sdk = [25])
    fun phone_numbers_below_26_is_unavailable() {
        val handler = handlerOf(PhoneNumbersPermission)

        assertFalse(handler.isAvailable(application))
        assertEquals(emptyList(), handler.requestedPermissions(application, 25))
    }

    @Test
    @Config(sdk = [25])
    fun answer_calls_below_26_is_unavailable() {
        val handler = handlerOf(AnswerPhoneCallsPermission)

        assertFalse(handler.isAvailable(application))
        assertEquals(emptyList(), handler.requestedPermissions(application, 25))
    }

    @Test
    fun no_telephony_is_unavailable() {
        // Only CALL_PHONE and ANSWER_PHONE_CALLS need a radio; reading phone state and numbers does
        // not.
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_TELEPHONY, false)

        assertFalse(handlerOf(CallPhonePermission).isAvailable(application))
        assertFalse(handlerOf(AnswerPhoneCallsPermission).isAvailable(application))
    }

    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler
}
