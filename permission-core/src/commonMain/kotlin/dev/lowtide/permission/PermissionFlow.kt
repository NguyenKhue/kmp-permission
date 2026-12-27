package dev.lowtide.permission

import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The way of one permission, from the button that needs it to the user's answer.
 *
 * The app calls [start] from that button, shows its own popup while [prompt] is not null, and
 * connects the popup's buttons to [confirm] and [dismiss]. The flow decides when a popup is due:
 * never right after the user said no, and always when the system showed nothing, so that a tap is
 * never without effect. Before the first system prompt there is one only with [explainFirst].
 *
 * Each [start] ends in exactly one [onResult], whichever way the user goes, unless [scope] ends
 * before.
 *
 * It knows no UI toolkit: anything that can collect [prompt] can show the popup. A screen in Compose gets
 * one from `rememberPermissionFlow` (`permission-ui-compose`); a ViewModel makes one in its own
 * scope, and then a request outlives the screen. Use it on the main thread, and give it a
 * main-thread [scope].
 *
 * @param explainFirst whether the app's popup also comes before the very first system prompt.
 * @param initialPrompt a popup that was open when the app's state was saved; the run goes on from it.
 * @param onOpenSettings only for an app that has to do more than open the page of [permission].
 */
@Stable
public class PermissionFlow(
    private val controller: PermissionController,
    private val permission: Permission,
    private val scope: CoroutineScope,
    private val explainFirst: Boolean = false,
    initialPrompt: PermissionPrompt? = null,
    private val onOpenSettings: () -> Unit = { controller.openSettings(permission) },
    private val onResult: (PermissionResult) -> Unit = {},
) {

    private val shown = MutableStateFlow(initialPrompt)

    /** What the app has to show now, or null for nothing. */
    public val prompt: StateFlow<PermissionPrompt?> = shown.asStateFlow()

    /** From [start] to [onResult]. */
    private var isRunning = initialPrompt != null

    /**
     * The user wants what needs the permission.
     *
     * Asks the system at once, or first shows [PermissionPrompt.Rationale] when the user has
     * already refused, or when nothing was asked yet and the app explains first. What is already
     * granted goes straight to the result. A call before the last run has ended does nothing.
     */
    public fun start() {
        if (isRunning) return
        isRunning = true
        run {
            val status = controller.status(permission)
            if (status == PermissionStatus.Denied || explainFirst && status == PermissionStatus.NotDetermined) {
                shown.value = PermissionPrompt.Rationale
            } else {
                ask()
            }
        }
    }

    /** The main button of the popup: does the [PermissionPrompt.action] of [prompt] and closes it. */
    public fun confirm() {
        val action = shown.value?.action ?: return
        shown.value = null
        when (action) {
            PermissionPrompt.Action.Ask -> run { ask() }
            PermissionPrompt.Action.OpenSettings -> {
                onOpenSettings()
                run { end(controller.status(permission), PermissionResult.End.OpenedSettings) }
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

    private fun leave() = run { end(controller.status(permission), PermissionResult.End.Dismissed) }

    private suspend fun ask() {
        val before = controller.status(permission)
        val answer = controller.ask(permission)
        val next = promptAfter(before, answer)
        if (next != null) shown.value = next else end(answer.status, PermissionResult.End.Answered)
    }

    private fun end(status: PermissionStatus, end: PermissionResult.End) {
        // Before the callback, which may start the next run.
        isRunning = false
        onResult(PermissionResult(status, end))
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
internal fun promptAfter(before: PermissionStatus, answer: PermissionAnswer): PermissionPrompt? =
    when (answer.status) {
        PermissionStatus.Granted, PermissionStatus.Unavailable -> null
        PermissionStatus.Restricted -> PermissionPrompt.Restricted
        is PermissionStatus.Limited -> when {
            !answer.isAnswered -> PermissionPrompt.UpgradeInSettings
            // Offered once: who keeps the part they gave has answered that too.
            before is PermissionStatus.Limited -> null
            else -> PermissionPrompt.Upgrade
        }
        // Closed without a choice, or nothing was shown; one more try tells which.
        PermissionStatus.NotDetermined -> PermissionPrompt.Rationale
        PermissionStatus.Denied -> null
        PermissionStatus.PermanentlyDenied ->
            if (answer.isAnswered) null else PermissionPrompt.Settings
    }
