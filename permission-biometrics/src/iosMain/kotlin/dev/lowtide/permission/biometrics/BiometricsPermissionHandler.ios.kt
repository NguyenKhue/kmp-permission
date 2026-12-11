@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.biometrics

import kotlinx.cinterop.value
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSBundle
import platform.Foundation.NSError
import platform.Foundation.NSLog
import platform.Foundation.NSUserDefaults
import platform.LocalAuthentication.LABiometryType
import platform.LocalAuthentication.LABiometryTypeFaceID
import platform.LocalAuthentication.LABiometryTypeNone
import platform.LocalAuthentication.LABiometryTypeOpticID
import platform.LocalAuthentication.LABiometryTypeTouchID
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAErrorBiometryNotAvailable
import platform.LocalAuthentication.LAErrorBiometryNotEnrolled
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/** The `NSUserDefaults` key that records that this app has asked iOS to use Face ID once. */
private const val ASKED_KEY = "dev.lowtide.permission.biometrics.asked"

/**
 * Maps LocalAuthentication's capability answer to the library's seven statuses.
 *
 * Only Face ID has a per-app permission: the first evaluation shows TCC's prompt, and a user who
 * turned it off for the app makes `canEvaluatePolicy` fail with `biometryNotAvailable`, which is
 * [PermissionStatus.PermanentlyDenied] — Settings is the only way back. Before this module asks,
 * an evaluable Face ID is [PermissionStatus.NotDetermined] rather than a grant, because the prompt
 * has not been answered.
 *
 * Touch ID and Optic ID have no per-app prompt, so an evaluable biometric is
 * [PermissionStatus.Granted] and one that cannot be evaluated (not enrolled, locked out, absent) is
 * [PermissionStatus.Unavailable]. A device with no biometric hardware at all reports
 * [LABiometryTypeNone] and reads [PermissionStatus.Unavailable]. A biometry type this SDK does not
 * know, or a Face ID failure other than the two handled cases, folds to
 * [PermissionStatus.PermanentlyDenied] / [PermissionStatus.Unavailable] rather than a false grant;
 * the log line exists to diagnose the day it happens.
 */
internal fun biometricsStatusOf(
    biometryType: LABiometryType,
    canEvaluate: Boolean,
    errorCode: Long?,
    asked: Boolean,
): PermissionStatus = when (biometryType) {
    LABiometryTypeNone -> PermissionStatus.Unavailable

    LABiometryTypeTouchID,
    LABiometryTypeOpticID -> if (canEvaluate) {
        PermissionStatus.Granted
    } else {
        PermissionStatus.Unavailable
    }

    LABiometryTypeFaceID -> when {
        canEvaluate -> if (asked) PermissionStatus.Granted else PermissionStatus.NotDetermined
        errorCode == LAErrorBiometryNotAvailable -> PermissionStatus.PermanentlyDenied
        errorCode == LAErrorBiometryNotEnrolled -> PermissionStatus.Unavailable
        else -> PermissionStatus.Unavailable
    }

    else -> {
        NSLog(
            "kmp-permission: unknown LABiometryType $biometryType, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Biometrics on iOS: `LAContext` and the Face ID TCC answer.
 *
 * LocalAuthentication reports no "authorized" bit — `canEvaluatePolicy` says only whether the
 * device can authenticate. For Touch ID and Optic ID that is the whole answer, but Face ID also
 * has a per-app permission, so [ASKED_KEY] records that this module requested it. A status read
 * never evaluates the policy (that would show an authentication dialog); it only asks whether it
 * could.
 *
 * [prompt] evaluates the policy with the reason from `NSFaceIDUsageDescription`. That first
 * evaluation is the Face ID permission prompt; whether the user then authenticates is irrelevant
 * — the controller re-reads [status], which sees the TCC answer. The flag is set before the call
 * so a status read racing the prompt knows the ask happened.
 */
internal class BiometricsIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSFaceIDUsageDescription")

    override suspend fun status(): PermissionStatus {
        val context = LAContext()
        // canEvaluatePolicy does not show anything; it only fills the error pointer. A context from
        // a newer iOS that reports an unknown biometry type is handled by the mapping.
        val (canEvaluate, errorCode) = memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val evaluates = context.canEvaluatePolicy(
                LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                error.ptr,
            )
            evaluates to error.value?.code
        }
        return biometricsStatusOf(context.biometryType, canEvaluate, errorCode, hasAsked())
    }

    override suspend fun prompt() {
        val reason =
            (NSBundle.mainBundle.objectForInfoDictionaryKey("NSFaceIDUsageDescription") as? String)
                ?: ""

        // Marked before evaluating: the first evaluation is what shows the prompt, and a status
        // read that races it must not report NotDetermined as if nothing had been asked.
        NSUserDefaults.standardUserDefaults.setBool(true, forKey = ASKED_KEY)

        val context = LAContext()
        // The reply may arrive on any queue and may arrive twice; it hops to the main queue, where
        // the handler lives, and resumes the continuation once. A resume after cancellation is
        // dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            context.evaluatePolicy(
                policy = LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                localizedReason = reason,
                reply = { _: Boolean, _: NSError? ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                },
            )
        }
    }

    private fun hasAsked(): Boolean = NSUserDefaults.standardUserDefaults.boolForKey(ASKED_KEY)
}

internal actual fun biometricsHandler(): PermissionHandler = BiometricsIosHandler()
