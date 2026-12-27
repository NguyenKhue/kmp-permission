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
 * A controller a test or a preview can substitute for the real one, so the sample does not need a
 * device. It walks the same states a real controller would, with the "system prompt" answered by
 * [answerAllow] instead of the user:
 *
 * - NotDetermined → Granted (allow) or Denied (deny)
 * - Denied → Granted (allow) or PermanentlyDenied (deny again)
 * - Granted, PermanentlyDenied, Limited, Restricted and Unavailable do not change: no prompt
 *   is shown
 *
 * Statuses are keyed by [samplePermissions], the same list the screen lists. [openSettings] plays
 * the user turning that permission on in the Settings app, and [openAppSettings] all of them.
 */
public class FakePermissionController : PermissionController {

    /** What the fake system prompt answers next. */
    public val answerAllow: MutableStateFlow<Boolean> = MutableStateFlow(true)

    private val statuses = MutableStateFlow(initial())

    /** Every status at once, for the screen to observe. */
    public val all: StateFlow<Map<Permission, PermissionStatus>> = statuses.asStateFlow()

    override fun statusNow(permission: Permission): PermissionStatus =
        statuses.value[permission] ?: PermissionStatus.NotDetermined

    override suspend fun status(permission: Permission): PermissionStatus = statusNow(permission)

    override suspend fun request(permission: Permission): PermissionStatus {
        delay(PROMPT_MILLIS) // the time a real prompt is on screen
        val allow = answerAllow.value
        statuses.update { current ->
            val status = current[permission] ?: PermissionStatus.NotDetermined
            val next = when (status) {
                PermissionStatus.NotDetermined ->
                    if (allow) PermissionStatus.Granted else PermissionStatus.Denied
                PermissionStatus.Denied ->
                    if (allow) PermissionStatus.Granted else PermissionStatus.PermanentlyDenied
                PermissionStatus.Granted,
                PermissionStatus.PermanentlyDenied,
                PermissionStatus.Restricted,
                PermissionStatus.Unavailable,
                is PermissionStatus.Limited -> status
            }
            current + (permission to next)
        }
        return status(permission)
    }

    override fun openSettings(permission: Permission) {
        statuses.update { current -> current + (permission to PermissionStatus.Granted) }
    }

    override fun openAppSettings() {
        statuses.update { current -> current.mapValues { PermissionStatus.Granted } }
    }

    /** Back to a fresh install: nothing asked yet. */
    public fun reset() {
        statuses.value = initial()
    }

    private fun initial(): Map<Permission, PermissionStatus> =
        samplePermissions.associateWith { PermissionStatus.NotDetermined }

    private companion object {
        const val PROMPT_MILLIS = 400L
    }
}
