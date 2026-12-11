package dev.lowtide.permission.storage

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun writeExternalStorageHandler(): PermissionHandler = sandboxIosHandler

/**
 * The iOS side of external-storage writing: the app's sandbox needs no permission.
 *
 * Every app writes inside its own container, so the honest answer is
 * [PermissionStatus.Granted] — not [PermissionStatus.Unavailable], because there is nothing to
 * unlock. No purpose string is needed, and [prompt] does nothing: sharing a file outside the
 * sandbox goes through the document picker, which the user decides per file.
 */
internal class SandboxIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = PermissionStatus.Granted

    override suspend fun prompt() = Unit
}

private val sandboxIosHandler: PermissionHandler = SandboxIosHandler()
