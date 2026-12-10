package dev.lowtide.permission

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The Android [PermissionController]: it infers one of the seven [PermissionStatus] values from the
 * public API set and runs dialogs through [PermissionRequester].
 *
 * Reading the status needs only the application context; only the rationale bit borrows the started
 * Activity from [ActivityTracker], and with no started Activity the rationale reads as `false`.
 *
 * The order in [status] is the design: `Unavailable` beats `Restricted` beats a grant; a permission
 * with no runtime dialog on this API level is `PermanentlyDenied` (Settings only); a lingering
 * rationale means the dialog can still show (`Denied`); and a permission that was asked before but
 * no longer explains itself is inferred as `PermanentlyDenied`. A first ask that ended with no
 * grant and no rationale is indistinguishable from a dismissal, so it stays [PermissionStatus.NotDetermined].
 */
internal class AndroidPermissionController(
    context: Context,
    private val tracker: ActivityTracker,
    private val requester: PermissionRequester,
    private val flags: AskedFlags,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) : PermissionController {

    private val appContext: Context = context.applicationContext

    override suspend fun status(permission: Permission): PermissionStatus {
        val handler = handlerOf(permission)

        if (!handler.isAvailable(appContext)) return PermissionStatus.Unavailable
        if (handler.isRestricted(appContext)) return PermissionStatus.Restricted
        handler.grantedStatus(appContext)?.let { return it }

        val requested = handler.requestedPermissions(sdkInt)
        // No runtime dialog on this API level (notifications below 33): the prompt will never
        // show, so only the Settings app can change it.
        if (requested.isEmpty()) return PermissionStatus.PermanentlyDenied
        if (hasRationale(requested)) return PermissionStatus.Denied
        if (flags.isSet(handler.flagKey)) return PermissionStatus.PermanentlyDenied
        return PermissionStatus.NotDetermined
    }

    override suspend fun request(permission: Permission): PermissionStatus {
        val handler = handlerOf(permission)
        val requested = handler.requestedPermissions(sdkInt)
        requireDeclared(requested)

        val before = status(permission)
        when (before) {
            // Asking is pointless: an existing grant, a missing capability, a policy block, or an
            // API level with no dialog. `PermanentlyDenied` is intentionally absent: the flag can
            // be stale after the user picks "ask every time" in Settings, so the dialog is tried
            // and the status heals itself.
            PermissionStatus.Granted,
            PermissionStatus.Unavailable,
            PermissionStatus.Restricted -> return before

            else -> Unit
        }
        if (requested.isEmpty()) return before

        val grants = requester.request(requested.toTypedArray())
        // A null result is "no answer" — no Activity, a finished Activity, a cancelled dialog —
        // and must leave the flag alone, or a first dismissal would later read as permanent.
        if (grants != null && (grants.values.any { it } || hasRationale(requested))) {
            flags.set(handler.flagKey)
        }

        // Read back rather than building from the map: the grants a dialog reports are not the
        // whole story (notifications can be off, a location grant can be coarse only).
        return status(permission)
    }

    override fun openAppSettings() {
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", appContext.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            appContext.startActivity(details)
        } catch (_: ActivityNotFoundException) {
            // A device without the app-details screen (some OEM builds, some TV images) still has
            // the top-level Settings, which is where the user would have to navigate anyway.
            appContext.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /**
     * The permission's Android handler, or a clear error when it was built for another platform or
     * is a custom permission that forgot one.
     */
    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as? AndroidPermissionHandler ?: throw IllegalStateException(
            "${permission::class.simpleName} is not usable on Android: its handler is not an " +
                "AndroidPermissionHandler. Use a permission object from a permission-* module.",
        )

    /**
     * The rationale as the public API reports it; no started Activity reads as no rationale.
     *
     * On main because [ActivityTracker] is main-thread only, and `status()` may be called from any
     * dispatcher.
     */
    private suspend fun hasRationale(permissions: List<String>): Boolean =
        withContext(Dispatchers.Main.immediate) {
            val activity = tracker.top() ?: return@withContext false
            permissions.any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }
        }

    /**
     * Fails when the app's manifest does not declare one of [permissions].
     *
     * The dialog would silently answer "denied" for an undeclared permission, which reads to the
     * app as a user refusal; a missing `<uses-permission>` is the host's bug, so it throws and
     * names the permission.
     */
    private fun requireDeclared(permissions: List<String>) {
        if (permissions.isEmpty()) return

        val declared = appContext.packageManager
            .getPackageInfo(appContext.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            ?.toSet()
            .orEmpty()
        val missing = permissions.firstOrNull { it !in declared } ?: return
        throw IllegalStateException(
            "$missing is not declared in AndroidManifest.xml. Add " +
                "<uses-permission android:name=\"$missing\" /> to the app's manifest: the " +
                "system answers a dialog for an undeclared permission with a denial, so the app " +
                "has to declare it.",
        )
    }
}
