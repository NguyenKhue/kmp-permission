package dev.lowtide.permission.location

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * Foreground location, as the app asks for it.
 *
 * Android: asks for `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` together, the way the system
 * prompt expects. Precise access reads [dev.lowtide.permission.PermissionStatus.Granted]; coarse-only
 * reads [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.ApproximateLocation], and asking again offers the upgrade to
 * precise. Its status is [dev.lowtide.permission.PermissionStatus.Unavailable] when the device has no
 * location hardware and [dev.lowtide.permission.PermissionStatus.Restricted] when a user restriction
 * disallows sharing location. Background location is not part of this module.
 *
 * iOS: foreground location through `CLLocationManager.authorizationStatus` and
 * `accuracyAuthorization`. Precise access reads [dev.lowtide.permission.PermissionStatus.Granted];
 * reduced accuracy reads [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.ApproximateLocation]; a denied app — including Location
 * Services switched off for it — reads [dev.lowtide.permission.PermissionStatus.PermanentlyDenied],
 * and a policy block reads [dev.lowtide.permission.PermissionStatus.Restricted]. Only when-in-use
 * is asked for. The app declares `NSLocationWhenInUseUsageDescription` in its `Info.plist`; a
 * missing key makes `PermissionController.request` throw.
 *
 * On Android the app must declare both `<uses-permission>` entries itself; a missing declaration
 * makes `PermissionController.request` throw.
 */
public object LocationPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = locationHandler()
}

/**
 * The platform implementation of [LocationPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun locationHandler(): PermissionHandler
