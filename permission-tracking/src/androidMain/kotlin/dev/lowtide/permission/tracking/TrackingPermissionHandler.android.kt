package dev.lowtide.permission.tracking

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun trackingHandler(): PermissionHandler = AndroidTrackingPermissionHandler

/**
 * Tracking on Android: no runtime permission, so a grant.
 *
 * Android has no dialog for ad tracking. The advertising ID is governed by the normal
 * `com.google.android.gms.permission.AD_ID` manifest permission — declared, never asked — and by
 * the user's ad settings; the app reads [PermissionStatus.Granted] and does not prompt, because
 * there is nothing the platform could show.
 */
private object AndroidTrackingPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "tracking"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun grantedStatus(context: Context): PermissionStatus = PermissionStatus.Granted
}
