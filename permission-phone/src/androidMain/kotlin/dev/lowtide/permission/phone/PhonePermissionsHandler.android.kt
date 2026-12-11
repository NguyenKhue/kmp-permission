package dev.lowtide.permission.phone

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun phoneStateHandler(): PermissionHandler = AndroidPhoneStatePermissionHandler

internal actual fun phoneNumbersHandler(): PermissionHandler = AndroidPhoneNumbersPermissionHandler

internal actual fun callPhoneHandler(): PermissionHandler = AndroidCallPhonePermissionHandler

internal actual fun answerPhoneCallsHandler(): PermissionHandler =
    AndroidAnswerPhoneCallsPermissionHandler

/**
 * Phone on Android: four manifest permissions with two different API floors.
 *
 * `READ_PHONE_STATE` and `CALL_PHONE` exist on every supported API level. Only `CALL_PHONE` checks
 * the telephony feature: `READ_PHONE_STATE` describes the platform rather than a radio, so it
 * stays requestable on a tablet with no SIM. `READ_PHONE_NUMBERS` and `ANSWER_PHONE_CALLS` arrived
 * in API 26, so below it the status is [PermissionStatus.Unavailable] and the request list is
 * empty: the controller reports the truth instead of asking for a permission the OS does not know.
 */
private object AndroidPhoneStatePermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "phone_state"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.READ_PHONE_STATE)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, Manifest.permission.READ_PHONE_STATE)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/** Phone numbers on Android: `READ_PHONE_NUMBERS` from API 26, nothing before it. */
private object AndroidPhoneNumbersPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "phone_numbers"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        if (sdkInt >= Build.VERSION_CODES.O) {
            listOf(Manifest.permission.READ_PHONE_NUMBERS)
        } else {
            emptyList()
        }

    override fun isAvailable(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            isGranted(context, Manifest.permission.READ_PHONE_NUMBERS)
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/** Placing calls on Android: `CALL_PHONE`, meaningful only where a radio exists. */
private object AndroidCallPhonePermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "call_phone"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.CALL_PHONE)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, Manifest.permission.CALL_PHONE)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/**
 * Answering calls on Android: `ANSWER_PHONE_CALLS` from API 26, and only on a phone.
 *
 * Both conditions matter: the permission does not exist before 26, and a tablet without a radio
 * has nothing to answer even when the permission is listed.
 */
private object AndroidAnswerPhoneCallsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "answer_phone_calls"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        if (sdkInt >= Build.VERSION_CODES.O) {
            listOf(Manifest.permission.ANSWER_PHONE_CALLS)
        } else {
            emptyList()
        }

    override fun isAvailable(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            isGranted(context, Manifest.permission.ANSWER_PHONE_CALLS)
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
