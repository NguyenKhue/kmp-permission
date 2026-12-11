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
 * Background ("Always") location, as the app asks for it, in two steps on both platforms.
 *
 * The first `PermissionController.request(LocationAlwaysPermission)` call asks for foreground
 * location only — the same prompt as [LocationPermission] — and reads back
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.ForegroundLocationOnly]. A later call asks for background
 * access. Keeping two steps on both platforms gives one behaviour everywhere: the foreground
 * dialog is not glued straight to an Android Settings page, and an iOS "Always" grant cannot
 * silently fall back to When-In-Use before the app has explained why it needs background.
 *
 * Android: foreground location is this permission's prerequisite. While it is missing, the status
 * is [LocationPermission]'s and a request asks only for foreground. From API 29 the second step
 * requests `ACCESS_BACKGROUND_LOCATION`, which the system answers with a Settings page rather than
 * a dialog; below API 29 background is part of the foreground grant, so any foreground grant
 * already means [dev.lowtide.permission.PermissionStatus.Granted]. Status is
 * [dev.lowtide.permission.PermissionStatus.Granted] once
 * `ACCESS_BACKGROUND_LOCATION` is granted, and [dev.lowtide.permission.PermissionStatus.Limited]
 * with [dev.lowtide.permission.LimitedReason.ForegroundLocationOnly] while only foreground is
 * held — a refused background upgrade reads the same way, so the UI can offer it again. Precise or
 * approximate foreground accuracy is [LocationPermission]'s business. The app declares
 * `ACCESS_BACKGROUND_LOCATION` (API 29+) together with the foreground permissions
 * `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`; a missing required declaration makes
 * `PermissionController.request` throw.
 *
 * iOS: status is `CLLocationManager.authorizationStatus`. `authorizedWhenInUse` is the partial
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.ForegroundLocationOnly], and `authorizedAlways` is
 * [dev.lowtide.permission.PermissionStatus.Granted] whatever the accuracy (precision again
 * belongs to [LocationPermission]). The first step asks `requestWhenInUseAuthorization`; the
 * second asks `requestAlwaysAuthorization`, at most once per app launch: iOS shows that upgrade
 * prompt once, and a second request in the same process returns without changing anything, so the
 * permission is not asked again until the next launch. The app declares both
 * `NSLocationWhenInUseUsageDescription` and `NSLocationAlwaysAndWhenInUseUsageDescription` in its
 * `Info.plist`; a missing key makes `PermissionController.request` throw.
 */
public object LocationAlwaysPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = locationAlwaysHandler()
}

/**
 * The platform implementation of [LocationAlwaysPermission].
 *
 * An `expect` function for the same reason as [locationHandler].
 */
internal expect fun locationAlwaysHandler(): PermissionHandler

/**
 * The platform implementation of [LocationPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun locationHandler(): PermissionHandler
