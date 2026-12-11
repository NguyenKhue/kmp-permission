package dev.lowtide.permission.ranging

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun uwbRangingHandler(): PermissionHandler = AndroidUwbRangingPermissionHandler

internal actual fun rangingHandler(): PermissionHandler = AndroidRangingPermissionHandler

/**
 * UWB ranging on Android: `UWB_RANGING` from API 31, and only with a UWB radio.
 *
 * Both conditions matter: the permission does not exist before API 31, and a device without
 * `FEATURE_UWB` has nothing to range against even where the permission is listed. Reading the
 * feature through a pure function keeps the availability rule testable.
 */
private object AndroidUwbRangingPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "uwb_ranging"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        uwbRangingPermissions(sdkInt)

    override fun isAvailable(context: Context): Boolean =
        uwbRangingAvailable(
            sdkInt = Build.VERSION.SDK_INT,
            hasUwbFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_UWB),
        )

    override fun grantedStatus(context: Context): PermissionStatus? {
        val available = uwbRangingAvailable(
            sdkInt = Build.VERSION.SDK_INT,
            hasUwbFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_UWB),
        )
        return if (available && isGranted(context, Manifest.permission.UWB_RANGING)) {
            PermissionStatus.Granted
        } else {
            null
        }
    }
}

/**
 * Generic ranging on Android: `RANGING` from API 36, nothing before it.
 *
 * The permission arrived with Android 16; below it the request list is empty and the status is
 * [PermissionStatus.Unavailable], so the controller reports the truth instead of asking for a
 * permission the OS does not know.
 */
private object AndroidRangingPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "ranging"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        rangingPermissions(sdkInt)

    override fun isAvailable(context: Context): Boolean =
        rangingAvailable(Build.VERSION.SDK_INT)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (rangingAvailable(Build.VERSION.SDK_INT) &&
            isGranted(context, Manifest.permission.RANGING)
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/**
 * The manifest permission UWB ranging asks for on [sdkInt].
 *
 * Pure, so both sides of the API 31 split can be tested without a Robolectric SDK level.
 */
internal fun uwbRangingPermissions(sdkInt: Int): List<String> =
    if (sdkInt >= Build.VERSION_CODES.S) {
        listOf(Manifest.permission.UWB_RANGING)
    } else {
        emptyList()
    }

/**
 * Whether UWB ranging can exist on [sdkInt]; pure so a test can pass the feature bit directly.
 *
 * API 31 knows the permission, and the radio is what makes it meaningful: a device without
 * `FEATURE_UWB` reads [PermissionStatus.Unavailable] rather than a permission it cannot use.
 */
internal fun uwbRangingAvailable(sdkInt: Int, hasUwbFeature: Boolean): Boolean =
    sdkInt >= Build.VERSION_CODES.S && hasUwbFeature

/**
 * The manifest permission generic ranging asks for on [sdkInt].
 *
 * Pure, so both sides of the API 36 split can be tested without a Robolectric SDK level.
 */
internal fun rangingPermissions(sdkInt: Int): List<String> =
    if (sdkInt >= RANGING_API) {
        listOf(Manifest.permission.RANGING)
    } else {
        emptyList()
    }

/** Whether [sdkInt] knows `RANGING`; pure for the same reason. */
internal fun rangingAvailable(sdkInt: Int): Boolean = sdkInt >= RANGING_API

/** The first API level that knows `android.permission.RANGING`. */
private const val RANGING_API: Int = 36

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
