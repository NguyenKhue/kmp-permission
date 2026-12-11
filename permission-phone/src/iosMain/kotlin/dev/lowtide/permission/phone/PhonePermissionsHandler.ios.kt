package dev.lowtide.permission.phone

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun phoneStateHandler(): PermissionHandler = unavailableIosHandler

internal actual fun phoneNumbersHandler(): PermissionHandler = unavailableIosHandler

internal actual fun callPhoneHandler(): PermissionHandler = unavailableIosHandler

internal actual fun answerPhoneCallsHandler(): PermissionHandler = unavailableIosHandler

internal actual fun addVoicemailHandler(): PermissionHandler = unavailableIosHandler

internal actual fun useSipHandler(): PermissionHandler = unavailableIosHandler

internal actual fun acceptHandoverHandler(): PermissionHandler = unavailableIosHandler

internal actual fun processOutgoingCallsHandler(): PermissionHandler = unavailableIosHandler

/**
 * The iOS side of every phone permission in this module: iOS has no such permission.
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

// Stateless, so one instance serves all eight objects of this module.
private val unavailableIosHandler: PermissionHandler = UnavailableIosHandler()
