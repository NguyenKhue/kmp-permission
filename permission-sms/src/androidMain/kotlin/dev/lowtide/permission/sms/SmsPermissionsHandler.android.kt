package dev.lowtide.permission.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun sendSmsHandler(): PermissionHandler = AndroidSendSmsPermissionHandler

internal actual fun readSmsHandler(): PermissionHandler = AndroidReadSmsPermissionHandler

internal actual fun receiveSmsHandler(): PermissionHandler = AndroidReceiveSmsPermissionHandler

/**
 * Sending SMS on Android: `SEND_SMS`, and only on a device with a radio.
 *
 * The permission itself is a normal runtime permission to the platform. Play's *hard-restricted*
 * class is the part that bites: a non-allowlisted install is answered with no dialog, which this
 * library cannot distinguish from a dismissal — see [SendSmsPermission]'s KDoc. [isAvailable]
 * covers the one signal the public API offers, the telephony feature.
 */
private object AndroidSendSmsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "send_sms"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.SEND_SMS)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, Manifest.permission.SEND_SMS)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/** Reading SMS on Android: `READ_SMS`, hard-restricted by Play like the other two. */
private object AndroidReadSmsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "read_sms"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.READ_SMS)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, Manifest.permission.READ_SMS)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/** Receiving SMS on Android: `RECEIVE_SMS`, hard-restricted by Play like the other two. */
private object AndroidReceiveSmsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "receive_sms"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.RECEIVE_SMS)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, Manifest.permission.RECEIVE_SMS)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
