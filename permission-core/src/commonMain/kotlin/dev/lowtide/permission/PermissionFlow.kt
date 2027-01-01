package dev.lowtide.permission

import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The way of a permission, or of the few that one feature needs, from its button to the user's answer.
 *
 * The app calls [start] from that button, shows its own popup while [prompt] is not null, and
 * connects the popup's buttons to [confirm] and [dismiss]. The flow decides when a popup is due:
 * never right after the user said no or closed the system's prompt, and always when the system showed
 * nothing, so that a tap is never without effect. Before the first system prompt there is one only
 * with [explainFirst].
 *
 * Each [start], and each [resume] that goes on, ends in exactly one [onResult], whichever way the user
 * goes, unless [scope] ends before.
 *
 * With several permissions, such as the camera and the microphone for a video, the app explains them
 * in one popup, the system asks for them in turn, and there is one result for all.
 *
 * It knows no UI toolkit: anything that can collect [prompt] can show the popup. A screen in Compose gets
 * one from `rememberPermissionFlow` (`permission-ui-compose`); a ViewModel makes one in its own
 * scope, and then a request outlives the screen. Use it on the main thread, and give it a
 * main-thread [scope].
 *
 * @param explainFirst whether no system prompt may come without the app's popup before it, not even the
 * very first. It is what Google Play asks for where data is used in a way the user would not expect, such as the
 * location in the background. The popup that leads to Settings counts as well: who had refused for good is asked at once
 * when they are back, so let it say what the permission is for. Somebody who has switched the permission off in
 * Settings may see two popups, for Android does not tell that before it was asked.
 * @param initialPrompt a popup that was open when the app's state was saved; the run goes on from it.
 * @param onOpenSettings only for an app that has to do more than open the page of the permissions it gets.
 */
@Stable
public class PermissionFlow(
    private val controller: PermissionController,
    private val permissions: List<Permission>,
    private val scope: CoroutineScope,
    private val explainFirst: Boolean = false,
    initialPrompt: PermissionPrompt? = null,
    private val onOpenSettings: (List<Permission>) -> Unit = { controller.openSettings(it) },
    private val onResult: (PermissionResult) -> Unit = {},
) {

    /** The way of the one [permission]. */
    public constructor(
        controller: PermissionController,
        permission: Permission,
        scope: CoroutineScope,
        explainFirst: Boolean = false,
        initialPrompt: PermissionPrompt? = null,
        onOpenSettings: (List<Permission>) -> Unit = { controller.openSettings(it) },
        onResult: (PermissionResult) -> Unit = {},
    ) : this(controller, listOf(permission), scope, explainFirst, initialPrompt, onOpenSettings, onResult)

    init {
        require(permissions.isNotEmpty()) { "A PermissionFlow needs a permission." }
    }

    private val shown = MutableStateFlow(initialPrompt)

    /** What the app has to show now, or null for nothing. */
    public val prompt: StateFlow<PermissionPrompt?> = shown.asStateFlow()

    /** From [start] to [onResult]. */
    private var isRunning = initialPrompt != null

    /** Those of [permissions] that this run is not through with. */
    private var left = when (initialPrompt) {
        null -> permissions
        else -> permissions.filter { it in initialPrompt.permissions || it in initialPrompt.waiting }
    }

    /** Those that a popup of this run has explained. */
    private val explained = mutableSetOf<Permission>()

    /** The last run ended on the way to Settings, and [resume] has not been called since. */
    private var isInSettings = false

    /** What the popup that led to Settings was about. */
    private var sentToSettings = emptyList<Permission>()

    /** Those with a part, of which the system has shown that it does not ask for the rest. */
    private val silent = mutableSetOf<Permission>()

    /**
     * The user wants what needs the permissions.
     *
     * Asks the system at once, or first shows [PermissionPrompt.Rationale] when the user has
     * already refused, or when nothing was asked yet and the app explains first. What is already
     * granted goes straight to the result. A call before the last run has ended does nothing.
     */
    public fun start() {
        begin(isBack = false)
    }

    /**
     * The user is back in the app. After Settings that a popup of this flow has opened, it goes on with
     * what they wanted: to the result when they allowed it there, and to the system prompt when they chose
     * "Ask every time". When they changed nothing, no popup comes up again. With [explainFirst] the popup that led to
     * Settings is the explanation for what was refused for good; one that reads as new or as refused once by now, such
     * as a part that was taken back, gets its own before the system asks. At any other time it does nothing, so a
     * screen can call it whenever it resumes. It is not called for the app: whoever does not want to go on by itself
     * leaves it out.
     *
     * The run that led to Settings has had its [onResult], with [PermissionResult.End.OpenedSettings];
     * this one has its own.
     */
    public fun resume() {
        if (isInSettings) begin(isBack = true)
    }

    private fun begin(isBack: Boolean) {
        if (isRunning) return
        isRunning = true
        isInSettings = false
        explained.clear()
        run {
            val statuses = permissions.associateWith { controller.status(it) }
            // Given another way, or taken back, the system may ask again.
            silent.removeAll { statuses[it] !is PermissionStatus.Limited }
            // While what they went to Settings for is missing, the others are left alone as well: they have
            // just been asked for.
            left = sentToSettings.filter { isBack && !statuses.getValue(it).isGranted }.ifEmpty { permissions }
            val refused = left.filter { statuses[it] == PermissionStatus.Denied }
            val fresh = left.filter { statuses[it] == PermissionStatus.NotDetermined }
            val extended = if (explainFirst) left.filter { asksWithoutBeingNew(it, statuses.getValue(it), isBack) } else emptyList()
            val isDue = extended.any { statuses[it] is PermissionStatus.Limited }
            if (refused.isNotEmpty() || explainFirst && fresh.isNotEmpty() || isDue) {
                // The system asks for all of them next, so the popup speaks of all of them.
                val (due, rest) = left.partition { it in refused || it in fresh || it in extended }
                shown.value = PermissionPrompt(PermissionPrompt.Kind.Rationale, due, waiting = rest.filterNot { statuses.getValue(it).isGranted })
            } else {
                ask(back = statuses.takeIf { isBack })
            }
        }
    }

    /** Whether the system may show its prompt for more of what was given, or again after Settings. */
    private suspend fun asksWithoutBeingNew(permission: Permission, status: PermissionStatus, isBack: Boolean): Boolean = when (status) {
        is PermissionStatus.Limited -> !isBack && permission !in silent && controller.canAsk(permission)
        else -> mayAskAfterSettings(permission, status, isBack)
    }

    /**
     * Whether the system may ask again for what was refused for good. Only asking tells whether they chose
     * "Ask every time" in Settings, and no popup comes before it: this flow has explained it just before Settings.
     */
    private suspend fun mayAskAfterSettings(permission: Permission, status: PermissionStatus, isBack: Boolean): Boolean =
        isBack && status == PermissionStatus.PermanentlyDenied && controller.mayAskAgain(permission)

    /** The main button of the popup: does the [PermissionPrompt.action] of [prompt] and closes it. */
    public fun confirm() {
        val prompt = shown.value ?: return
        shown.value = null
        when (prompt.action) {
            PermissionPrompt.Action.Ask -> {
                explained += prompt.permissions
                run { ask() }
            }
            PermissionPrompt.Action.OpenSettings -> {
                onOpenSettings(prompt.permissions)
                run {
                    isInSettings = true
                    sentToSettings = prompt.permissions
                    end(PermissionResult.End.OpenedSettings)
                }
            }
            PermissionPrompt.Action.None -> leave()
        }
    }

    /** Closes the popup, without asking for anything. */
    public fun dismiss() {
        if (shown.value == null) return
        shown.value = null
        leave()
    }

    private fun leave() = run { end(PermissionResult.End.Dismissed) }

    /** @param back where each permission stood when the user came back from Settings, null for any other run. */
    private suspend fun ask(back: Map<Permission, PermissionStatus>? = null) {
        val isBack = back != null
        val due = left.associateWith {
            val before = controller.status(it)
            val kind = when {
                // Who left it at a part in Settings has chosen that. A part that only the answer for
                // another one has brought, such as the location in the foreground, was not chosen yet.
                isBack && before is PermissionStatus.Limited ->
                    if (explainFirst && back[it] !is PermissionStatus.Limited) PermissionPrompt.Kind.Upgrade else null
                // Otherwise it would have been explained first: the no is a moment old, and it was for another one.
                isBack && explainFirst && before == PermissionStatus.Denied -> null
                explainFirst && it !in explained && !mayAskAfterSettings(it, before, isBack) -> promptWithoutAsking(before)
                else -> controller.ask(it).let { answer ->
                    if (answer.status is PermissionStatus.Limited && !answer.isShown) silent += it
                    promptAfter(before, answer)
                }
            }
            when {
                // A button that asks for the rest must not lead to a system that shows nothing.
                kind == PermissionPrompt.Kind.Upgrade && !controller.canAsk(it) -> null
                // Who comes back from Settings without a change has just had that popup.
                isBack && kind != null && kind.action != PermissionPrompt.Action.Ask -> null
                else -> kind
            }
        }
        left = left.filter { due[it] != null }
        val next = PermissionPrompt.Kind.entries.firstOrNull { it in due.values }
        if (next != null) {
            val (now, later) = left.partition { due[it] == next }
            shown.value = PermissionPrompt(next, now, waiting = later)
        } else {
            end(PermissionResult.End.Answered)
        }
    }

    private suspend fun end(end: PermissionResult.End) {
        val result = PermissionResult(permissions.associateWith { controller.status(it) }, end)
        // Before the callback, which may start the next run.
        isRunning = false
        onResult(result)
    }

    private fun run(step: suspend () -> Unit) {
        scope.launch {
            var isDone = false
            try {
                step()
                isDone = true
            } finally {
                // A missing declaration throws. The button must not stay dead after it.
                if (!isDone) isRunning = false
            }
        }
    }
}

/** The popup that is due after the system was asked, null for none. */
internal fun promptAfter(before: PermissionStatus, answer: PermissionAnswer): PermissionPrompt.Kind? =
    when (answer.status) {
        PermissionStatus.Granted, PermissionStatus.Unavailable -> null
        PermissionStatus.Restricted -> PermissionPrompt.Kind.Restricted
        is PermissionStatus.Limited -> when {
            !answer.isShown -> PermissionPrompt.Kind.UpgradeInSettings
            // Offered once: who keeps the part they gave has answered that too.
            before is PermissionStatus.Limited -> null
            else -> PermissionPrompt.Kind.Upgrade
        }
        // Who closed the prompt without a choice has seen it; the next tap asks again.
        PermissionStatus.NotDetermined, PermissionStatus.PermanentlyDenied ->
            if (answer.isShown) null else PermissionPrompt.Kind.Settings
        PermissionStatus.Denied -> null
    }

/** The popup for a permission the system must not be asked for yet, because nothing was explained. */
private fun promptWithoutAsking(status: PermissionStatus): PermissionPrompt.Kind? = when (status) {
    PermissionStatus.Granted, PermissionStatus.Unavailable -> null
    PermissionStatus.Restricted -> PermissionPrompt.Kind.Restricted
    is PermissionStatus.Limited -> PermissionPrompt.Kind.UpgradeInSettings
    PermissionStatus.PermanentlyDenied -> PermissionPrompt.Kind.Settings
    PermissionStatus.NotDetermined, PermissionStatus.Denied -> PermissionPrompt.Kind.Rationale
}
