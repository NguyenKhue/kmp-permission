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
import kotlin.test.assertTrue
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
    fun add_voicemail_requests_add_voicemail() {
        assertEquals(
            listOf(Manifest.permission.ADD_VOICEMAIL),
            handlerOf(AddVoicemailPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun use_sip_requests_use_sip() {
        assertEquals(
            listOf(Manifest.permission.USE_SIP),
            handlerOf(UseSipPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun accept_handover_requests_accept_handover_on_28() {
        assertEquals(
            listOf(Manifest.permission.ACCEPT_HANDOVER),
            handlerOf(AcceptHandoverPermission).requestedPermissions(application, 28),
        )
        assertTrue(acceptHandoverAvailable(28))
    }

    @Test
    fun accept_handover_below_28_is_unavailable() {
        val handler = handlerOf(AcceptHandoverPermission)

        assertEquals(emptyList(), handler.requestedPermissions(application, 27))
        assertFalse(acceptHandoverAvailable(27))
    }

    @Test
    fun process_outgoing_calls_requests_process_outgoing_calls() {
        assertEquals(
            listOf(Manifest.permission.PROCESS_OUTGOING_CALLS),
            handlerOf(ProcessOutgoingCallsPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun every_flag_key_is_distinct() {
        val flagKeys = listOf(
            PhoneStatePermission,
            PhoneNumbersPermission,
            CallPhonePermission,
            AnswerPhoneCallsPermission,
            AddVoicemailPermission,
            UseSipPermission,
            AcceptHandoverPermission,
            ProcessOutgoingCallsPermission,
        ).map { handlerOf(it).flagKey }

        assertEquals(flagKeys.size, flagKeys.toSet().size)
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
