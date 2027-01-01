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
 * second asks `requestAlwaysAuthorization`, once: iOS shows that upgrade prompt a single time and
 * ignores every later request, so after it only Settings can give the rest. It can be asked again when
 * the status was `notDetermined` in between, as after "Allow Once". The app declares both
 * `NSLocationWhenInUseUsageDescription` and `NSLocationAlwaysAndWhenInUseUsageDescription` in its
 * `Info.plist`; a missing key makes `PermissionController.request` throw.
 */
public object LocationAlwaysPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = locationAlwaysHandler()
}

/**
 * Precise foreground location, as the app asks for it: full accuracy, with approximate as the
 * partial state whose upgrade it can request.
 *
 * It is the same access as [LocationPermission] with precision made explicit. Use it when the app
 * truly needs full accuracy; an app that can work with an approximate position should ask
 * [LocationPermission] and keep the approximate grant, because iOS treats the upgrade prompt as a
 * separate, deliberate ask.
 *
 * Android: the platform has one location permission pair, so this is [LocationPermission]'s own
 * handler. `ACCESS_FINE_LOCATION` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; coarse-only reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.ApproximateLocation], and asking again requests both
 * permissions, which is how the system offers the upgrade. A missing precision concept means the
 * purpose string is unused here. [purposeKey] exists for iOS and is still required on Android, so
 * one instance works on both platforms.
 *
 * iOS 14+: status is `CLLocationManager.authorizationStatus` plus `accuracyAuthorization`. No
 * location grant yet reads [dev.lowtide.permission.PermissionStatus.NotDetermined] and the request
 * shows the When-In-Use prompt, exactly like [LocationPermission]. An authorized grant with full
 * accuracy reads [dev.lowtide.permission.PermissionStatus.Granted]; reduced accuracy reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.ApproximateLocation] and the request can still show the
 * upgrade, because `canPrompt` treats that partial grant as open. The upgrade calls
 * `requestTemporaryFullAccuracyAuthorizationWithPurposeKey`, which is **temporary**: full accuracy
 * lasts until the app spends enough time in the background or is restarted, after which the user
 * is asked again the next time the app requests it. The app declares
 * `NSLocationWhenInUseUsageDescription` and `NSLocationTemporaryUsageDescriptionDictionary`, a
 * dictionary containing [purposeKey] with the purpose string for the upgrade; a missing key makes
 * `PermissionController.request` throw, and a dictionary without [purposeKey] throws from the
 * upgrade itself.
 */
public class PreciseLocationPermission(
    public val purposeKey: String,
) : Permission {

    init {
        require(purposeKey.isNotBlank()) {
            "PreciseLocationPermission needs a purpose key: iOS looks the reason for the temporary " +
                "full-accuracy upgrade up in NSLocationTemporaryUsageDescriptionDictionary, so a " +
                "blank key has no purpose string to show."
        }
    }

    @PermissionModuleApi
    override val handler: PermissionHandler = preciseLocationHandler(purposeKey)

    override fun equals(other: Any?): Boolean =
        other is PreciseLocationPermission && other.purposeKey == purposeKey

    override fun hashCode(): Int = purposeKey.hashCode()

    override fun toString(): String = "PreciseLocationPermission(purposeKey=$purposeKey)"
}

/**
 * The platform implementation of [PreciseLocationPermission].
 *
 * An `expect` function for the same reason as [locationHandler].
 */
internal expect fun preciseLocationHandler(purposeKey: String): PermissionHandler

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
