package dev.lowtide.permission.biometrics

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.util.Log
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun biometricsHandler(): PermissionHandler = AndroidBiometricsPermissionHandler

/**
 * Biometrics on Android: no runtime permission, but hardware and enrolment still matter.
 *
 * `USE_BIOMETRIC` is a normal permission the app declares in its manifest and the system grants at
 * install, so there is no dialog and the request list is empty. The status is still
 * [PermissionStatus.Granted] only when the device can actually authenticate: from API 29
 * `BiometricManager.canAuthenticate` reports success, no hardware, no enrolment or a hardware
 * unavailable state, and below API 29 `FEATURE_FINGERPRINT` is the only signal the platform
 * offers. An app targeting 30 or later asks for `BIOMETRIC_WEAK` so the common face and finger
 * sensors are included; an app on API 29 uses the no-argument form.
 *
 * A device that cannot authenticate reads [PermissionStatus.Unavailable] rather than a refusal:
 * there is no permission the user could grant to change it.
 *
 * `canAuthenticate` throws a `SecurityException` when the app does not declare `USE_BIOMETRIC`
 * (`USE_FINGERPRINT` below API 28). The declaration is therefore required: `request()` reports it
 * missing, and `status()` logs it and reads [PermissionStatus.Unavailable] instead of crashing, since
 * such an app cannot use biometrics at all.
 */
private object AndroidBiometricsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "biometrics"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun requiredPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(biometricDeclaration(sdkInt))

    override fun isAvailable(context: Context): Boolean = try {
        canAuthenticate(context)
    } catch (missing: SecurityException) {
        Log.w(
            TAG,
            "kmp-permission: declare ${biometricDeclaration(Build.VERSION.SDK_INT)} in the manifest; " +
                "reading biometrics as unavailable",
            missing,
        )
        false
    }

    // isAvailable catches what an app without the declaration gets.
    @SuppressLint("MissingPermission")
    private fun canAuthenticate(context: Context): Boolean = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ->
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
            context.getSystemService(BiometricManager::class.java)
                ?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
        else -> context.getSystemService(BiometricManager::class.java)
            ?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    }

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isAvailable(context)) PermissionStatus.Granted else null
}

/** The install-time permission `BiometricManager` checks: `USE_FINGERPRINT` before API 28. */
@Suppress("DEPRECATION")
internal fun biometricDeclaration(sdkInt: Int): String =
    if (sdkInt >= Build.VERSION_CODES.P) Manifest.permission.USE_BIOMETRIC else Manifest.permission.USE_FINGERPRINT

private const val TAG = "kmp-permission"
