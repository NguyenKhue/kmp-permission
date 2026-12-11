package dev.lowtide.permission.localnetwork

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun localNetworkHandler(): PermissionHandler =
    AndroidLocalNetworkPermissionHandler

/**
 * Local network on Android: `ACCESS_LOCAL_NETWORK` once API 37 gates it for this app.
 *
 * Android 17 (API 37) introduced the runtime permission, but only for an app targeting 37 or
 * later: a device below 37, or an app targeting below 37, can already talk to the local network,
 * so there is nothing to ask and the status is [PermissionStatus.Granted] with an empty request.
 * The choice needs both the running API level and the app's target level, which is why it lives in
 * a pure function.
 */
private object AndroidLocalNetworkPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "local_network"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        localNetworkRequestedPermissions(sdkInt, context.applicationInfo.targetSdkVersion)

    override fun grantedStatus(context: Context): PermissionStatus? {
        // Re-read the platform level here: `grantedStatus` has no sdkInt parameter, and the
        // controller's status and request paths must agree on which permission is in play.
        val requested = localNetworkRequestedPermissions(
            sdkInt = Build.VERSION.SDK_INT,
            targetSdk = context.applicationInfo.targetSdkVersion,
        )
        // An empty request means the OS does not gate local network traffic for this app.
        if (requested.isEmpty()) return PermissionStatus.Granted

        return if (requested.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
    }
}

/**
 * The manifest permissions local network asks for on [sdkInt] for an app targeting [targetSdk].
 *
 * Pure, so the four combinations — old OS/new target, new OS/old target, new OS/new target and old
 * OS/old target — can be tested without a Robolectric SDK level. Below API 37 the permission does
 * not exist and the OS does not gate the traffic; only an app targeting 37 or later on API 37 or
 * later has a dialog to show.
 */
internal fun localNetworkRequestedPermissions(sdkInt: Int, targetSdk: Int): List<String> =
    if (sdkInt >= LOCAL_NETWORK_API && targetSdk >= LOCAL_NETWORK_API) {
        listOf(Manifest.permission.ACCESS_LOCAL_NETWORK)
    } else {
        emptyList()
    }

/** The first API level that has `ACCESS_LOCAL_NETWORK`. */
private const val LOCAL_NETWORK_API: Int = 37
