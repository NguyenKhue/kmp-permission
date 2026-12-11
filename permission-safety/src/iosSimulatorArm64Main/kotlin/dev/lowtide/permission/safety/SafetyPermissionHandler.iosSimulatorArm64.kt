package dev.lowtide.permission.safety

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

/**
 * Crash Detection on the simulator: [PermissionStatus.Unavailable].
 *
 * The simulator has no crash detection hardware, and Kotlin/Native ships SafetyKit bindings for
 * devices only, so there is nothing to call here. The device implementation lives in `iosArm64Main`.
 */
internal object CrashDetectionSimulatorHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = PermissionStatus.Unavailable

    override suspend fun prompt() = Unit
}

internal actual fun crashDetectionHandler(): PermissionHandler = CrashDetectionSimulatorHandler
