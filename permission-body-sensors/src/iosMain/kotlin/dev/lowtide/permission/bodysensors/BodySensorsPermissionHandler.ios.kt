package dev.lowtide.permission.bodysensors

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun bodySensorsHandler(): PermissionHandler = unavailableIosHandler

internal actual fun bodySensorsBackgroundHandler(): PermissionHandler = unavailableIosHandler

/**
 * The iOS side of the body-sensors permission: iOS has no such permission.
 *
 * The status is [PermissionStatus.Unavailable], no purpose string is needed, and [prompt] does
 * nothing. The controller's default `canPrompt` is false for [PermissionStatus.Unavailable], so
 * `PermissionController.request` never reaches [prompt]; the empty implementation only keeps a
 * direct caller from waiting for a prompt that cannot appear.
 */
internal class UnavailableIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = PermissionStatus.Unavailable

    override suspend fun prompt() = Unit
}

private val unavailableIosHandler: PermissionHandler = UnavailableIosHandler()
