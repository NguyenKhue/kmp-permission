package dev.lowtide.permission.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.UserManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun locationHandler(): PermissionHandler = AndroidLocationPermissionHandler

internal actual fun locationAlwaysHandler(): PermissionHandler =
    AndroidLocationAlwaysPermissionHandler

@Suppress("UNUSED_PARAMETER") // the purpose key is an iOS detail
internal actual fun preciseLocationHandler(purposeKey: String): PermissionHandler =
    AndroidLocationPermissionHandler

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

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        foregroundLocationPermissions

    override fun isAvailable(context: Context): Boolean = hasLocationFeature(context)

    override fun isRestricted(context: Context): Boolean = isLocationSharingRestricted(context)

    override fun grantedStatus(context: Context): PermissionStatus? = when {
        isLocationGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ->
            PermissionStatus.Granted
        isLocationGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION) ->
            PermissionStatus.Limited(LimitedReason.ApproximateLocation)
        else -> null
    }
}

/**
 * Background location on Android: a second request after foreground, never before it.
 *
 * From API 29 `ACCESS_BACKGROUND_LOCATION` is a permission of its own, and from API 30 the system
 * answers the request with a Settings page ("Allow all the time") instead of a dialog. Below API 29 the
 * foreground grant already covers background, so this handler reads any foreground grant — precise
 * or approximate — as [PermissionStatus.Granted], with no partial state of its own.
 *
 * [prerequisite] is what keeps the two steps ordered: the controller reports foreground location's
 * status while it is missing and asks for it first, so background is never requested on its own.
 * A background upgrade the user refused reads as
 * [PermissionStatus.Limited] with [LimitedReason.ForegroundLocationOnly] — the honest answer, since
 * foreground access is still held — and `Limited` is not a state a request skips, so asking again
 * opens the Settings page.
 */
private object AndroidLocationAlwaysPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "location_always"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        if (sdkInt >= Build.VERSION_CODES.Q) {
            listOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            // Before API 29 background access is part of the foreground grant.
            foregroundLocationPermissions
        }

    override val prerequisite: Permission? = LocationPermission

    override fun isAvailable(context: Context): Boolean = hasLocationFeature(context)

    override fun isRestricted(context: Context): Boolean = isLocationSharingRestricted(context)

    override fun grantedStatus(context: Context): PermissionStatus? {
        val fine = isLocationGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = isLocationGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

        // Background is not a runtime permission of its own before API 29: whatever foreground
        // grant there is already includes it.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return if (fine || coarse) PermissionStatus.Granted else null
        }

        return when {
            isLocationGranted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ->
                PermissionStatus.Granted
            fine || coarse ->
                PermissionStatus.Limited(LimitedReason.ForegroundLocationOnly)
            else -> null
        }
    }
}

/** The foreground pair, in the order the system dialog expects. */
private val foregroundLocationPermissions: List<String> = listOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/** Shared by both location handlers: the device has location hardware. */
private fun hasLocationFeature(context: Context): Boolean =
    context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION)

/** Shared by both location handlers: a user restriction disallows sharing location. */
private fun isLocationSharingRestricted(context: Context): Boolean =
    context.getSystemService(UserManager::class.java)
        ?.hasUserRestriction(UserManager.DISALLOW_SHARE_LOCATION) == true

private fun isLocationGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
