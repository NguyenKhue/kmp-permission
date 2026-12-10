package dev.lowtide.permission.sample

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Stands in for the real controller until the platform code lands. Walks the same states a
 * real one would, with the "system prompt" answered by [answerAllow] instead of the user:
 *
 * - NotDetermined → Granted (allow) or Denied (deny)
 * - Denied → Granted (allow) or DeniedPermanently (deny again)
 * - Granted and DeniedPermanently do not change: no prompt is shown
 *
 * [openAppSettings] plays the user turning every permission on in the Settings app.
 */
public class FakePermissionController : PermissionController {

    /** What the fake system prompt answers next. */
    public val answerAllow: MutableStateFlow<Boolean> = MutableStateFlow(true)

    private val statuses = MutableStateFlow(initial())

    /** Every status at once, for the screen to observe. */
    public val all: StateFlow<Map<Permission, PermissionStatus>> = statuses.asStateFlow()

    override suspend fun status(permission: Permission): PermissionStatus = statuses.value.getValue(permission)

    override suspend fun request(permission: Permission): PermissionStatus {
        delay(PROMPT_MILLIS) // the time a real prompt is on screen
        val allow = answerAllow.value
        statuses.update { current ->
            val next = when (current.getValue(permission)) {
                PermissionStatus.NotDetermined -> if (allow) PermissionStatus.Granted else PermissionStatus.Denied
                PermissionStatus.Denied -> if (allow) PermissionStatus.Granted else PermissionStatus.DeniedPermanently
                PermissionStatus.Granted -> PermissionStatus.Granted
                PermissionStatus.DeniedPermanently -> PermissionStatus.DeniedPermanently
            }
            current + (permission to next)
        }
        return status(permission)
    }

    override fun openAppSettings() {
        statuses.update { current -> current.mapValues { PermissionStatus.Granted } }
    }

    /** Back to a fresh install: nothing asked yet. */
    public fun reset() {
        statuses.value = initial()
    }

    private fun initial(): Map<Permission, PermissionStatus> =
        Permission.entries.associateWith { PermissionStatus.NotDetermined }

    private companion object {
        const val PROMPT_MILLIS = 400L
    }
}
