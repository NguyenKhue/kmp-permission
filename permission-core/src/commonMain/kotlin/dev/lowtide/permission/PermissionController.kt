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

    public suspend fun request(permission: Permission): PermissionStatus

    /** Opens this app's page in the system Settings app. */
    public fun openAppSettings()
}
