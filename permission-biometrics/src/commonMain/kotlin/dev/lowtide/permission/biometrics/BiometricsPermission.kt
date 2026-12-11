package dev.lowtide.permission.biometrics

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The biometrics ("Face ID / Touch ID") permission, as the app asks for it.
 *
 * Android: there is no runtime permission to ask for — `USE_BIOMETRIC` is a normal permission the
 * app declares in its manifest and the system grants at install — so the status is
 * [dev.lowtide.permission.PermissionStatus.Granted] with an empty request. It is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] when the device has no biometric hardware
 * or has no biometric enrolled, which is what `BiometricManager.canAuthenticate` reports (API 29+;
 * below 29, `FEATURE_FINGERPRINT`). An app that only needs the Fingerprint API below API 28 asks
 * for `USE_FINGERPRINT` itself; this permission covers the `BiometricPrompt` path.
 *
 * iOS: there is no status API either, and unlike Android the first Face ID evaluation shows a
 * per-app permission prompt. This module records in `NSUserDefaults` under
 * `dev.lowtide.permission.biometrics.asked` that the prompt was requested and reads the answer
 * with `LAContext.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics)`:
 *
 * - no biometric hardware (`biometryType` none) reads
 *   [dev.lowtide.permission.PermissionStatus.Unavailable];
 * - Touch ID or Optic ID needs no per-app permission, so an evaluable biometric reads
 *   [dev.lowtide.permission.PermissionStatus.Granted] and an unenrolled one reads
 *   [dev.lowtide.permission.PermissionStatus.Unavailable];
 * - Face ID that cannot be evaluated with `LAErrorBiometryNotAvailable` means the user turned
 *   Face ID off for this app, so it reads
 *   [dev.lowtide.permission.PermissionStatus.PermanentlyDenied]; an evaluable Face ID reads
 *   [dev.lowtide.permission.PermissionStatus.Granted] once this module has asked and
 *   [dev.lowtide.permission.PermissionStatus.NotDetermined] before that.
 *
 * A request on a Face ID device evaluates the policy with the reason from
 * `NSFaceIDUsageDescription`, which is the prompt; the authentication result does not matter, only
 * the permission answer. On Touch ID and Optic ID a request shows nothing: the status is already
 * granted. The app declares `NSFaceIDUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 */
public object BiometricsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = biometricsHandler()
}

/**
 * The platform implementation of [BiometricsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun biometricsHandler(): PermissionHandler
