package dev.lowtide.permission.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.UserManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun locationHandler(): PermissionHandler = AndroidLocationPermissionHandler

/**
 * Foreground location on Android: precise and coarse together, with coarse-only as a partial grant.
 *
 * The order matters. FINE is checked first, because a user who allowed precise access also holds
 * COARSE; a user who chose "approximate" holds COARSE only and is [PermissionStatus.Limited], never
 * [PermissionStatus.PermanentlyDenied]. Asking again requests both, which is how the system offers
 * the upgrade to precise.
 */
private object AndroidLocationPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "location"

    override fun requestedPermissions(sdkInt: Int): List<String> = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION)

    override fun isRestricted(context: Context): Boolean =
        context.getSystemService(UserManager::class.java)
            ?.hasUserRestriction(UserManager.DISALLOW_SHARE_LOCATION) == true

    override fun grantedStatus(context: Context): PermissionStatus? = when {
        isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) -> PermissionStatus.Granted
        isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION) ->
            PermissionStatus.Limited(LimitedReason.ApproximateLocation)
        else -> null
    }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
