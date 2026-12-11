package dev.lowtide.permission.nearbywifi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun nearbyWifiHandler(): PermissionHandler = AndroidNearbyWifiPermissionHandler

/**
 * Nearby Wi-Fi on Android: `NEARBY_WIFI_DEVICES` from API 33, fine location before it.
 *
 * The permission was renamed by the platform, not removed: below API 33 the system gates Wi-Fi
 * scan and connect with `ACCESS_FINE_LOCATION`, so a device on an older OS reports fine location's
 * grant instead of [PermissionStatus.Unavailable]. A device with no Wi-Fi radio is
 * [PermissionStatus.Unavailable] on every level.
 */
private object AndroidNearbyWifiPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "nearby_wifi"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(nearbyWifiPermission(sdkInt))

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (ContextCompat.checkSelfPermission(context, nearbyWifiPermission(Build.VERSION.SDK_INT)) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/** The manifest permission that gates nearby Wi-Fi on [sdkInt]. */
private fun nearbyWifiPermission(sdkInt: Int): String =
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.NEARBY_WIFI_DEVICES
    } else {
        Manifest.permission.ACCESS_FINE_LOCATION
    }
