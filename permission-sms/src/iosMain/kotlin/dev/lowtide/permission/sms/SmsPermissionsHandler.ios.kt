package dev.lowtide.permission.sms

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun sendSmsHandler(): PermissionHandler = unavailableIosHandler

internal actual fun readSmsHandler(): PermissionHandler = unavailableIosHandler

internal actual fun receiveSmsHandler(): PermissionHandler = unavailableIosHandler

internal actual fun receiveMmsHandler(): PermissionHandler = unavailableIosHandler

internal actual fun receiveWapPushHandler(): PermissionHandler = unavailableIosHandler

internal actual fun readCellBroadcastsHandler(): PermissionHandler = unavailableIosHandler

/**
 * The iOS side of every SMS permission in this module: iOS has no such permission.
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

// Stateless, so one instance serves all six objects of this module.
private val unavailableIosHandler: PermissionHandler = UnavailableIosHandler()
