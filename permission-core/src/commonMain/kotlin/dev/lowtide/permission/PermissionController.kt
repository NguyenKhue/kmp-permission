package dev.lowtide.permission

/**
 * Reads and requests runtime permissions.
 *
 * The platforms differ in how a controller comes into existence, not in what it does: Android
 * needs an Activity to launch the dialog from, so a host installs it once with
 * `PermissionsAndroid.install`; iOS asks each framework directly, so `PermissionsIos.controller`
 * is ready without an install step. Either way the caller sees the same seven
 * [PermissionStatus] values and writes no platform branches.
 *
 * An app may implement it itself, as a fake for its tests. What a later version adds here comes with
 * a default, so that such a fake still compiles.
 */
public interface PermissionController {
    /**
     * Where [permission] stands, without waiting, or null when the system does not say it at once.
     *
     * For the first frame of a screen, or a service that has to decide before it starts. On the
     * main thread it is null only for the few iOS permissions whose framework answers through a
     * callback, such as notifications. On another thread Android still knows a granted permission
     * at once, but not how one was refused, and iOS knows nothing. [status] always has an answer.
     *
     * This default knows nothing at once either.
     */
    public fun statusNow(permission: Permission): PermissionStatus? = null

    /** Where [permission] stands, waiting for the system where it has to. */
    public suspend fun status(permission: Permission): PermissionStatus

    /**
     * Asks the OS for [permission] and returns the status re-read after the system prompt closes.
     *
     * A dismissed prompt reads [PermissionStatus.NotDetermined], not a separate "cancelled"
     * result. Throws when the app has not declared the permission (the Android manifest entry or
     * the iOS Info.plist usage key): that is a programming error, not a status.
     */
    public suspend fun request(permission: Permission): PermissionStatus

    /**
     * Asks for each of [permissions] in turn, and returns where each one stands.
     *
     * One system prompt follows the other, also after a refusal. A screen that has to explain
     * something in between uses a [PermissionFlow], which takes several permissions too.
     */
    public suspend fun request(permissions: List<Permission>): Map<Permission, PermissionStatus> =
        permissions.associateWith { request(it) }

    /**
     * [request], and whether the user answered the system prompt.
     *
     * This default compares the status before and after, which is exact where every answer changes
     * the status (iOS, or a fake in a test). A platform that knows more overrides it.
     */
    public suspend fun ask(permission: Permission): PermissionAnswer {
        val before = status(permission)
        val after = request(permission)
        // Still not determined after asking is a prompt that was interrupted, not one that never came.
        return PermissionAnswer(after, isAnswered = after != before, isShown = after != before || after == PermissionStatus.NotDetermined)
    }

    /**
     * Whether [ask] can still bring up a system prompt from where [permission] stands now.
     *
     * It matters for a [PermissionStatus.Limited] one: the system asks once more for the precise
     * location, but never for the rest of the photos. [PermissionStatus.PermanentlyDenied] says no
     * here, also on Android, where that is a conclusion; see [mayAskAgain].
     */
    public suspend fun canAsk(permission: Permission): Boolean = when (status(permission)) {
        PermissionStatus.NotDetermined, PermissionStatus.Denied, is PermissionStatus.Limited -> true
        PermissionStatus.Granted,
        PermissionStatus.PermanentlyDenied,
        PermissionStatus.Restricted,
        PermissionStatus.Unavailable -> false
    }

    /**
     * [canAsk], and also yes where only asking would tell.
     *
     * Android never says that it has stopped asking. Somebody who was refused for good and then chose
     * "Ask every time" in Settings still reads [PermissionStatus.PermanentlyDenied], and would be asked.
     */
    public suspend fun mayAskAgain(permission: Permission): Boolean = canAsk(permission)

    /**
     * Opens the page of the system Settings app where [permission] can be changed.
     *
     * That is the permission's own page where the system has one (notifications), and otherwise
     * this app's page, as [openAppSettings], which is all that this default opens.
     */
    public fun openSettings(permission: Permission): Unit = openAppSettings()

    /** Opens the page where [permissions] can be changed: that of the only one, or this app's page. */
    public fun openSettings(permissions: List<Permission>) {
        val only = permissions.singleOrNull()
        if (only == null) openAppSettings() else openSettings(only)
    }

    /** Opens this app's page in the system Settings app. */
    public fun openAppSettings()
}
