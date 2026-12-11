package dev.lowtide.permission.tracking

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The ad-tracking permission, as the app asks for it.
 *
 * Android: the platform has no runtime permission for tracking — the advertising ID is governed by
 * the normal `com.google.android.gms.permission.AD_ID` manifest permission and by the user's ad
 * settings — so the status is [dev.lowtide.permission.PermissionStatus.Granted] and the request
 * asks for nothing. An app that reads the advertising ID declares `AD_ID` itself.
 *
 * iOS: `ATTrackingManager.trackingAuthorizationStatus`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; `restricted` and `denied` read the matching
 * statuses. The prompt is shown only while the app is active: iOS drops a request from any other
 * state without calling back, so `prompt()` returns at once there and the current status is what
 * the caller sees. The app declares `NSUserTrackingUsageDescription` in its `Info.plist`; a missing
 * key makes `PermissionController.request` throw.
 */
public object TrackingPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = trackingHandler()
}

/**
 * The platform implementation of [TrackingPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun trackingHandler(): PermissionHandler
