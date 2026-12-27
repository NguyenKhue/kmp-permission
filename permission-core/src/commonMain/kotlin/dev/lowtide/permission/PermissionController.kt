package dev.lowtide.permission

/**
 * Reads and requests runtime permissions.
 *
 * The platforms differ in how a controller comes into existence, not in what it does: Android
 * needs an Activity to launch the dialog from, so a host installs it once with
 * `PermissionsAndroid.install`; iOS asks each framework directly, so `PermissionsIos.controller`
 * is ready without an install step. Either way the caller sees the same seven
 * [PermissionStatus] values and writes no platform branches.
 */
public interface PermissionController {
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
     * [request], and whether the user answered the system prompt.
     *
     * This default compares the status before and after, which is exact where every answer changes
     * the status (iOS, or a fake in a test). A platform that knows more overrides it.
     */
    public suspend fun ask(permission: Permission): PermissionAnswer {
        val before = status(permission)
        val after = request(permission)
        return PermissionAnswer(after, isAnswered = after != before)
    }

    /** Opens this app's page in the system Settings app. */
    public fun openAppSettings()
}
