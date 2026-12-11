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

internal actual fun receiveMmsHandler(): PermissionHandler = AndroidReceiveMmsPermissionHandler

internal actual fun receiveWapPushHandler(): PermissionHandler =
    AndroidReceiveWapPushPermissionHandler

internal actual fun readCellBroadcastsHandler(): PermissionHandler =
    AndroidReadCellBroadcastsPermissionHandler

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

/**
 * Receiving MMS on Android: `RECEIVE_MMS`, hard-restricted by Play like the SMS permissions.
 *
 * The handler asks for it and checks telephony like the others: an MMS arrives over the carrier's
 * network, so a device with no radio cannot use the grant.
 */
private object AndroidReceiveMmsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "receive_mms"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.RECEIVE_MMS)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, Manifest.permission.RECEIVE_MMS)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/** Receiving WAP push on Android: `RECEIVE_WAP_PUSH`, hard-restricted like the SMS permissions. */
private object AndroidReceiveWapPushPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "receive_wap_push"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.RECEIVE_WAP_PUSH)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, Manifest.permission.RECEIVE_WAP_PUSH)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/**
 * Reading cell broadcasts on Android: `READ_CELL_BROADCASTS`, hard-restricted by the platform.
 *
 * The permission is not in the public `Manifest.permission` constants, so the string is local. Like
 * the SMS permissions it needs a radio, and Play's hard-restricted class means a non-allowlisted
 * install is answered with no dialog — see [ReadCellBroadcastsPermission]'s KDoc.
 */
private object AndroidReadCellBroadcastsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "read_cell_broadcasts"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(READ_CELL_BROADCASTS)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, READ_CELL_BROADCASTS)) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/** The cell-broadcast permission, absent from the `Manifest.permission` constants. */
private const val READ_CELL_BROADCASTS: String = "android.permission.READ_CELL_BROADCASTS"

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
