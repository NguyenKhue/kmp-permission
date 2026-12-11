package dev.lowtide.permission.speech

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun speechHandler(): PermissionHandler = AndroidSpeechPermissionHandler

/**
 * Speech on Android: no permission of its own, so a grant.
 *
 * Android has no speech permission: recognition is gated by the microphone alone, and the app asks
 * for `MicrophonePermission` separately. Reporting [PermissionStatus.Granted] with an empty request
 * list is the meaningful answer — hiding speech recognition behind a permission that does not
 * exist would be wrong.
 */
private object AndroidSpeechPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "speech"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun grantedStatus(context: Context): PermissionStatus = PermissionStatus.Granted
}
