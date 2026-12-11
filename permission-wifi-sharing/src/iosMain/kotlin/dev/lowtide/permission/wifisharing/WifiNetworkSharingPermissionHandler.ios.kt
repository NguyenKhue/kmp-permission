package dev.lowtide.permission.wifisharing

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

/**
 * The status this module always reports: [PermissionStatus.Unavailable].
 *
 * WiFiInfrastructure has no authorization getter and authorizes one `ASAccessory` at a time, so
 * there is no app-wide answer to read. Kept as a named function so the decision is visible and
 * testable instead of being buried in the handler.
 */
internal fun wifiSharingStatus(): PermissionStatus = PermissionStatus.Unavailable

/**
 * Wi-Fi network sharing on iOS: nothing to read, by design.
 *
 * See [WifiNetworkSharingPermission] for the API that made a status-only permission impossible.
 * The handler declares no `Info.plist` key because it never prompts; an app that shares a network
 * drives `WINetworkSharingController` itself.
 */
internal class WifiSharingIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = wifiSharingStatus()

    override suspend fun prompt() {
        // Never reached: the controller only prompts when the status is NotDetermined, and this
        // handler always reports Unavailable.
    }
}

internal actual fun wifiSharingHandler(): PermissionHandler = WifiSharingIosHandler()
