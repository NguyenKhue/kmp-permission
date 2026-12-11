package dev.lowtide.permission.nearbywifi

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The nearby Wi-Fi permission, as the app asks for it.
 *
 * Android: from API 33 `android.permission.NEARBY_WIFI_DEVICES`, which gates scanning for and
 * connecting to nearby access points without location; below API 33 the same work is gated by
 * `android.permission.ACCESS_FINE_LOCATION`. Its status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] when the device has no Wi-Fi feature.
 *
 * iOS: there is no nearby-Wi-Fi runtime permission — joining a network through
 * `NEHotspotConfiguration` needs the Hotspot Configuration entitlement and shows no prompt — so the
 * status is [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare `<uses-permission android:name="android.permission.NEARBY_WIFI_DEVICES" />`
 * on API 33+ and `ACCESS_FINE_LOCATION` below it (typically with `maxSdkVersion="32"` when it does
 * not need location otherwise) itself; a missing declaration makes `PermissionController.request`
 * throw.
 */
public object NearbyWifiPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = nearbyWifiHandler()
}

/**
 * The platform implementation of [NearbyWifiPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun nearbyWifiHandler(): PermissionHandler
