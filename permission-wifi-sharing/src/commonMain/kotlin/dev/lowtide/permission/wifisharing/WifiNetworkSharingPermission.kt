package dev.lowtide.permission.wifisharing

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Wi-Fi network sharing permission, as the app asks for it.
 *
 * This module reports [dev.lowtide.permission.PermissionStatus.Unavailable] on every platform, and
 * that is a decision rather than missing work: the real WiFiInfrastructure API (iOS 26.2) cannot
 * be expressed as a status-only permission.
 *
 * On iOS, sharing is authorized per accessory, not per app. `WINetworkSharingController` is built
 * with `init(for accessory: ASAccessory)` from the app's own AccessorySetupKit session, and its
 * only authorization call is `requestAuthorization() async throws -> AuthorizationState`; there is
 * no `authorizationState` getter, so the current state cannot be read without showing the prompt.
 * The states are `undetermined`, `denied`, `askToShare` and `automatic` — there is no `approved`.
 * An app that wants the prompt must therefore keep the `ASAccessory` it obtained from
 * AccessorySetupKit and drive `WINetworkSharingController` itself; a library that held the
 * accessory type in `commonMain` would not compile for Android, and a library that asked with no
 * accessory would have nothing to ask about. Reporting `Unavailable` keeps a status read honest
 * instead of returning `NotDetermined` forever or prompting from a status call.
 *
 * The app needs the entitlement `com.apple.developer.wifi-infrastructure` with the
 * `WiFiNetworkSharing` capability and a Wi-Fi Infrastructure provider extension carrying
 * `com.apple.developer.accessory-transport-extension`; there is no `Info.plist` usage key for the
 * authorization itself. Nothing here links a Swift package, so this module needs no
 * `integrateLinkagePackage` step.
 *
 * Android: [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing,
 * and the app declares no permission for it. Android has `WifiNetworkSuggestion` and the
 * `WifiNetworkSpecifier` APIs, but no user permission for sharing a saved network with an
 * accessory.
 */
public object WifiNetworkSharingPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = wifiSharingHandler()
}

/**
 * The platform implementation of [WifiNetworkSharingPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun wifiSharingHandler(): PermissionHandler
