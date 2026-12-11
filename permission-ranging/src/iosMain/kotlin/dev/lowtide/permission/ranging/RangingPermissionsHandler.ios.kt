package dev.lowtide.permission.ranging

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun uwbRangingHandler(): PermissionHandler = unavailableIosHandler

internal actual fun rangingHandler(): PermissionHandler = unavailableIosHandler

/**
 * The iOS side of every ranging permission in this module: Nearby Interaction has no status API.
 *
 * UWB and generic ranging both go through Nearby Interaction, which exposes no authorization
 * status and no prompt of its own: a session is authorized by exchanging the other device's
 * `NIDiscoveryToken`, and the user consent happens in that exchange rather than in a system dialog
 * this library could show. The honest status is therefore
 * [PermissionStatus.Unavailable], no purpose string is needed, and [prompt] does nothing.
 */
internal class UnavailableIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = PermissionStatus.Unavailable

    override suspend fun prompt() = Unit
}

// Stateless, so one instance serves both objects of this module.
private val unavailableIosHandler: PermissionHandler = UnavailableIosHandler()
