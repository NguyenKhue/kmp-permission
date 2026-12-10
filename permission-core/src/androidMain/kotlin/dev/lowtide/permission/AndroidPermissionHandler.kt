package dev.lowtide.permission

import android.content.Context

/**
 * What an Android permission module tells [AndroidPermissionController] about its permission.
 *
 * Every member is a plain function of the application context (plus the API level for the
 * manifest permissions), so the controller can infer the whole [PermissionStatus] without the
 * module knowing about activities, dialogs or the "already asked" flag.
 */
@PermissionModuleApi
public interface AndroidPermissionHandler : PermissionHandler {

    /**
     * The key of this permission's "already asked" flag in the library's `SharedPreferences`.
     *
     * Stable across releases, because renaming it would forget every upgrade's history: `camera`,
     * `microphone`, `notifications`, `location`.
     */
    public val flagKey: String

    /**
     * The manifest permissions a dialog asks for on [sdkInt], in the order to ask them.
     *
     * An empty list means this API level has no runtime dialog for the permission (notifications
     * below API 33): only the system Settings app can change it.
     */
    public fun requestedPermissions(sdkInt: Int): List<String>

    /** Whether the hardware or OS capability exists; false reads [PermissionStatus.Unavailable]. */
    public fun isAvailable(context: Context): Boolean = true

    /**
     * Whether a public policy signal blocks the permission; true reads
     * [PermissionStatus.Restricted].
     */
    public fun isRestricted(context: Context): Boolean = false

    /**
     * [PermissionStatus.Granted] or [PermissionStatus.Limited] when the app has some access, null
     * when it has none.
     */
    public fun grantedStatus(context: Context): PermissionStatus?
}
