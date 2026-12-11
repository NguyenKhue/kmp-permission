package dev.lowtide.permission.biometrics

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.LocalAuthentication.LABiometryTypeFaceID
import platform.LocalAuthentication.LABiometryTypeNone
import platform.LocalAuthentication.LABiometryTypeOpticID
import platform.LocalAuthentication.LABiometryTypeTouchID
import platform.LocalAuthentication.LAErrorBiometryNotAvailable
import platform.LocalAuthentication.LAErrorBiometryNotEnrolled

/** The LocalAuthentication mapping, without a device that can authenticate. */
class BiometricsPermissionHandlerIosTest {

    @Test
    fun no_biometry_hardware_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        biometricsStatusOf(
            biometryType = LABiometryTypeNone,
            canEvaluate = false,
            errorCode = null,
            asked = false,
        ),
    )

    @Test
    fun touch_id_that_can_evaluate_is_granted_without_a_prompt() = assertEquals(
        PermissionStatus.Granted,
        biometricsStatusOf(
            biometryType = LABiometryTypeTouchID,
            canEvaluate = true,
            errorCode = null,
            asked = false,
        ),
    )

    @Test
    fun touch_id_that_cannot_evaluate_is_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        biometricsStatusOf(
            biometryType = LABiometryTypeTouchID,
            canEvaluate = false,
            errorCode = LAErrorBiometryNotEnrolled,
            asked = false,
        ),
    )

    @Test
    fun optic_id_that_can_evaluate_is_granted() = assertEquals(
        PermissionStatus.Granted,
        biometricsStatusOf(
            biometryType = LABiometryTypeOpticID,
            canEvaluate = true,
            errorCode = null,
            asked = false,
        ),
    )

    @Test
    fun face_id_before_the_first_ask_is_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        biometricsStatusOf(
            biometryType = LABiometryTypeFaceID,
            canEvaluate = true,
            errorCode = null,
            asked = false,
        ),
    )

    @Test
    fun face_id_after_the_first_ask_is_granted() = assertEquals(
        PermissionStatus.Granted,
        biometricsStatusOf(
            biometryType = LABiometryTypeFaceID,
            canEvaluate = true,
            errorCode = null,
            asked = true,
        ),
    )

    @Test
    fun face_id_switched_off_for_the_app_is_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        biometricsStatusOf(
            biometryType = LABiometryTypeFaceID,
            canEvaluate = false,
            errorCode = LAErrorBiometryNotAvailable,
            asked = true,
        ),
    )

    @Test
    fun face_id_not_enrolled_is_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        biometricsStatusOf(
            biometryType = LABiometryTypeFaceID,
            canEvaluate = false,
            errorCode = LAErrorBiometryNotEnrolled,
            asked = false,
        ),
    )

    @Test
    fun face_id_failing_for_another_reason_is_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        biometricsStatusOf(
            biometryType = LABiometryTypeFaceID,
            canEvaluate = false,
            errorCode = -1L,
            asked = true,
        ),
    )

    @Test
    fun an_unknown_biometry_type_is_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        biometricsStatusOf(
            biometryType = 99L,
            canEvaluate = true,
            errorCode = null,
            asked = true,
        ),
    )
}
