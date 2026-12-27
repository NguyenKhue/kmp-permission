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
 * never right after the user said no, and always when the system showed nothing, so that a tap is
 * never without effect. Before the first system prompt there is one only with [explainFirst].
 *
 * Each [start] ends in exactly one [onResult], whichever way the user goes, unless [scope] ends
 * before.
 *
 * With several permissions, such as the camera and the microphone for a video, the app explains them
 * in one popup, the system asks for them in turn, and there is one result for all.
 *
 * It knows no UI toolkit: anything that can collect [prompt] can show the popup. A screen in Compose gets
 * one from `rememberPermissionFlow` (`permission-ui-compose`); a ViewModel makes one in its own
 * scope, and then a request outlives the screen. Use it on the main thread, and give it a
 * main-thread [scope].
 *
 * @param explainFirst whether the app's popup also comes before the very first system prompt.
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

    /**
     * The user wants what needs the permissions.
     *
     * Asks the system at once, or first shows [PermissionPrompt.Rationale] when the user has
     * already refused, or when nothing was asked yet and the app explains first. What is already
     * granted goes straight to the result. A call before the last run has ended does nothing.
     */
    public fun start() {
        if (isRunning) return
        isRunning = true
        run {
            left = permissions
            val statuses = permissions.associateWith { controller.status(it) }
            val refused = permissions.filter { statuses[it] == PermissionStatus.Denied }
            val fresh = permissions.filter { statuses[it] == PermissionStatus.NotDetermined }
            if (refused.isNotEmpty() || explainFirst && fresh.isNotEmpty()) {
                // The system asks for all of them next, so the popup speaks of all of them.
                val (due, rest) = permissions.partition { it in refused || it in fresh }
                shown.value = PermissionPrompt(PermissionPrompt.Kind.Rationale, due, waiting = rest.filterNot { statuses.getValue(it).isGranted })
            } else {
                ask()
            }
        }
    }

    /** The main button of the popup: does the [PermissionPrompt.action] of [prompt] and closes it. */
    public fun confirm() {
        val prompt = shown.value ?: return
        shown.value = null
        when (prompt.action) {
            PermissionPrompt.Action.Ask -> run { ask() }
            PermissionPrompt.Action.OpenSettings -> {
                onOpenSettings(prompt.permissions)
                run { end(PermissionResult.End.OpenedSettings) }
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

    private suspend fun ask() {
        val due = left.associateWith {
            val before = controller.status(it)
            promptAfter(before, controller.ask(it))
                // A button that asks for the rest must not lead to a system that shows nothing.
                .takeUnless { kind -> kind == PermissionPrompt.Kind.Upgrade && !controller.canAsk(it) }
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
            !answer.isAnswered -> PermissionPrompt.Kind.UpgradeInSettings
            // Offered once: who keeps the part they gave has answered that too.
            before is PermissionStatus.Limited -> null
            else -> PermissionPrompt.Kind.Upgrade
        }
        // Closed without a choice, or nothing was shown; one more try tells which.
        PermissionStatus.NotDetermined -> PermissionPrompt.Kind.Rationale
        PermissionStatus.Denied -> null
        PermissionStatus.PermanentlyDenied ->
            if (answer.isAnswered) null else PermissionPrompt.Kind.Settings
    }
