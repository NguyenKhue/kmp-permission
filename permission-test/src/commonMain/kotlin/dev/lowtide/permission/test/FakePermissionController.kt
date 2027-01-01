package dev.lowtide.permission.test

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionAnswer
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionStatus

/** What the user does with a system prompt of [FakePermissionController]. */
public sealed interface FakeAnswer {

    /** Gives all of it. */
    public data object Allow : FakeAnswer

    /** Gives only a part, such as the approximate location. */
    public class AllowPart(public val reason: LimitedReason) : FakeAnswer

    /** Says no. Who has given a part before keeps it at that. */
    public data object Refuse : FakeAnswer

    /** Closes the prompt without choosing. */
    public data object Close : FakeAnswer

    /**
     * Never sees a prompt: the system refuses by itself, as Android does when the permission was switched
     * off in Settings although it reads as never asked.
     */
    public data object NotAsked : FakeAnswer
}

/**
 * A [PermissionController] for the tests of an app, with a pretended system and user behind it.
 *
 * Set where a permission stands, say what the user will do, then look at what was asked:
 *
 * ```kotlin
 * val permissions = FakePermissionController(CameraPermission to PermissionStatus.Denied)
 * permissions.user = { FakeAnswer.Refuse }
 * // … tap the button …
 * assertEquals(listOf(CameraPermission), permissions.prompted)
 * ```
 *
 * It asks as Android does: a first refusal reads [PermissionStatus.Denied], the next one
 * [PermissionStatus.PermanentlyDenied], and then there is no prompt any more. With
 * [asksOnlyOnce] it does as iOS, where the first refusal is the last, and who gave a part (some
 * photos, some contacts) is not asked for the rest. It is not made for several threads at once.
 */
public class FakePermissionController(
    vararg statuses: Pair<Permission, PermissionStatus>,
    private val asksOnlyOnce: Boolean = false,
) : PermissionController {

    private val statuses = statuses.toMap().toMutableMap()
    private val shownPrompts = mutableListOf<Permission>()
    private val openedPages = mutableListOf<Permission?>()

    /** Those that keep the part they were given: the system no longer asks for the rest. */
    private val settled = mutableSetOf<Permission>()

    /** What the user does with the prompt for a permission. It allows everything until it is set. */
    public var user: (Permission) -> FakeAnswer = { FakeAnswer.Allow }

    /** The permissions the system has shown a prompt for, in order. */
    public val prompted: List<Permission> get() = shownPrompts.toList()

    /** The Settings pages that were opened, in order; null is the page of the app. */
    public val settingsOpened: List<Permission?> get() = openedPages.toList()

    /** Changes where [permission] stands, as the user can in Settings. */
    public operator fun set(permission: Permission, status: PermissionStatus) {
        statuses[permission] = status
        settled -= permission
    }

    /** [PermissionStatus.NotDetermined] for a permission nothing was said about. */
    override fun statusNow(permission: Permission): PermissionStatus =
        statuses[permission] ?: PermissionStatus.NotDetermined

    override suspend fun status(permission: Permission): PermissionStatus = statusNow(permission)

    override suspend fun request(permission: Permission): PermissionStatus = ask(permission).status

    override suspend fun canAsk(permission: Permission): Boolean = when (statusNow(permission)) {
        PermissionStatus.NotDetermined, PermissionStatus.Denied -> true
        is PermissionStatus.Limited -> !asksOnlyOnce && permission !in settled
        PermissionStatus.Granted,
        PermissionStatus.PermanentlyDenied,
        PermissionStatus.Restricted,
        PermissionStatus.Unavailable -> false
    }

    override suspend fun ask(permission: Permission): PermissionAnswer {
        val before = statusNow(permission)
        if (!canAsk(permission)) return PermissionAnswer(before, isAnswered = false)

        val answer = user(permission)
        if (answer == FakeAnswer.NotAsked) {
            statuses[permission] = if (before is PermissionStatus.Limited) before else PermissionStatus.PermanentlyDenied
            return PermissionAnswer(statusNow(permission), isAnswered = false)
        }
        shownPrompts += permission
        val after = when (answer) {
            FakeAnswer.Allow -> PermissionStatus.Granted
            is FakeAnswer.AllowPart -> PermissionStatus.Limited(answer.reason)
            FakeAnswer.Close, FakeAnswer.NotAsked -> before
            FakeAnswer.Refuse -> when {
                before is PermissionStatus.Limited -> before
                before == PermissionStatus.Denied || asksOnlyOnce -> PermissionStatus.PermanentlyDenied
                else -> PermissionStatus.Denied
            }
        }
        statuses[permission] = after
        if (before is PermissionStatus.Limited && answer != FakeAnswer.Close) settled += permission
        return PermissionAnswer(after, isAnswered = answer != FakeAnswer.Close, isShown = true)
    }

    override fun openSettings(permission: Permission) {
        openedPages += permission
    }

    override fun openAppSettings() {
        openedPages += null
    }
}
