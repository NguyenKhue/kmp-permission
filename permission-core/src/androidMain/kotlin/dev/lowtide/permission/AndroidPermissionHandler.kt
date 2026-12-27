package dev.lowtide.permission

import android.content.Context
import android.content.Intent

/**
 * What an Android permission module tells [AndroidPermissionController] about its permission.
 *
 * Every member is a plain function of the application context (plus the API level for the
 * manifest permissions), so the controller can infer the whole [PermissionStatus] without the
 * module knowing about activities, dialogs or the "already asked" flag.
 *
 * The controller filters [requestedPermissions] down to the permissions the app's manifest
 * declares and asks [prerequisite] first, so a module only has to describe its own permission.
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
     * The manifest permissions a dialog could ask for on [sdkInt], in the order to ask them.
     *
     * [context] is the application context: a permission that depends on the app's target SDK
     * level (body sensors below API 36 and from it) has to read `applicationInfo` at runtime.
     *
     * This list is what the module can ask for, not what every host must declare: the controller
     * asks only the entries the app declares. An empty list means this API level has no runtime
     * dialog for the permission (notifications below API 33): only the system Settings app can
     * change it.
     */
    public fun requestedPermissions(context: Context, sdkInt: Int): List<String>

    /**
     * The subset of [requestedPermissions] the app must declare in its manifest.
     *
     * The rest is asked only if the app declares it, because a declaration has a cost of its own
     * (Play reviews `READ_MEDIA_VIDEO` and `WRITE_CONTACTS`). A missing required permission makes
     * [PermissionController.request] throw and name it; a missing optional one only shortens the
     * dialog.
     *
     * Defaults to every requested permission, which is right for a module with a single one.
     */
    public fun requiredPermissions(context: Context, sdkInt: Int): List<String> =
        requestedPermissions(context, sdkInt)

    /**
     * A permission that must be [PermissionStatus.Granted] or [PermissionStatus.Limited] first.
     *
     * While it is not, [PermissionController.status] reports the prerequisite's status and
     * [PermissionController.request] asks the prerequisite instead of this permission: background
     * location cannot be asked before foreground location, and "background: not determined"
     * would hide why.
     */
    public val prerequisite: Permission? get() = null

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

    /**
     * The Settings page where this permission itself can be changed, null for the app's own page.
     *
     * A device without that page falls back to the app's page, so the module need not check.
     */
    public fun settingsIntent(context: Context): Intent? = null
}
