package dev.lowtide.permission

/**
 * Reads and requests runtime permissions.
 *
 * Skeleton: no platform implementation yet. Android needs an Activity (or a
 * registered ActivityResult launcher) to request from, which is what
 * `permission-ui-compose` will supply; iOS asks each framework directly.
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

    /** Opens this app's page in the system Settings app. */
    public fun openAppSettings()
}
