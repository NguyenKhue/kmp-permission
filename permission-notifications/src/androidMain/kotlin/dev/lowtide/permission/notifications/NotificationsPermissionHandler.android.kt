package dev.lowtide.permission.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun notificationsHandler(): PermissionHandler = AndroidNotificationsPermissionHandler

/**
 * Notifications on Android: no hardware, no restriction, and two ways to be turned off.
 *
 * API 33 and later gate `POST_NOTIFICATIONS` behind a runtime dialog, so that is the requested
 * permission. Below 33 there is no dialog at all (an empty list), but the user can still turn
 * notifications off in Settings; either way `areNotificationsEnabled()` is the truth, so a granted
 * permission with notifications switched off reads as not granted.
 */
private object AndroidNotificationsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "notifications"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            PermissionStatus.Granted
        } else {
            null
        }

    override fun settingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            // The names that API 24 and 25 read, from before the extra above was public.
            .putExtra("app_package", context.packageName)
            .putExtra("app_uid", context.applicationInfo.uid)
}
