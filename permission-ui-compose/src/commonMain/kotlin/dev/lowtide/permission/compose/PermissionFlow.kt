package dev.lowtide.permission.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionAnswer
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The way of one permission, from the button that needs it to the user's answer.
 *
 * The app calls [start] from that button, shows its own popup while [prompt] is not null, and
 * connects the popup's buttons to [confirm] and [dismiss]. The flow decides when a popup is due:
 * never before the first system prompt, never right after the user said no, and always when the
 * system showed nothing, so that a tap is never without effect.
 *
 * It is a plain class: a screen gets one from [rememberPermissionFlow], and a ViewModel that wants
 * a request to outlive its screen makes one in its own scope. Use it on the main thread, and give
 * it a main-thread [scope].
 */
@Stable
public class PermissionFlow(
    private val controller: PermissionController,
    private val permission: Permission,
    private val scope: CoroutineScope,
    initialPrompt: PermissionPrompt? = null,
    private val onOpenSettings: () -> Unit = controller::openAppSettings,
    private val onAnswer: (PermissionStatus) -> Unit = {},
) {

    /** What the app has to show now, or null for nothing. */
    public var prompt: PermissionPrompt? by mutableStateOf(initialPrompt)
        private set

    private var running: Job? = null

    /**
     * The user wants what needs the permission.
     *
     * Asks the system at once, or first shows [PermissionPrompt.Rationale] when the user has
     * already refused. `onAnswer` gets the status after every system prompt, and also at once when
     * the permission is already granted. A call while another is running does nothing.
     */
    public fun start() {
        run {
            if (controller.status(permission) == PermissionStatus.Denied) {
                prompt = PermissionPrompt.Rationale
            } else {
                ask()
            }
        }
    }

    /** The main button of the popup: does the [PermissionPrompt.action] of [prompt] and closes it. */
    public fun confirm() {
        val action = prompt?.action ?: return
        dismiss()
        when (action) {
            PermissionPrompt.Action.Ask -> run { ask() }
            PermissionPrompt.Action.OpenSettings -> onOpenSettings()
            PermissionPrompt.Action.None -> Unit
        }
    }

    /** Closes the popup, without asking for anything. */
    public fun dismiss() {
        prompt = null
    }

    private suspend fun ask() {
        prompt = null
        val before = controller.status(permission)
        val answer = controller.ask(permission)
        prompt = promptAfter(before, answer)
        onAnswer(answer.status)
    }

    private fun run(block: suspend () -> Unit) {
        if (running?.isActive != true) running = scope.launch { block() }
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

/**
 * A [PermissionFlow] for [permission] that lives as long as this place in the composition. An open
 * popup survives a rotation; a system prompt that is up during one still counts, but its popup and
 * its [onAnswer] are lost with the old screen, so read the status again on resume.
 *
 * [controller] is the one the host provided through [LocalPermissionController]. [onOpenSettings]
 * replaces the app's Settings page where a closer one exists, such as Android's notification page.
 */
@Composable
public fun rememberPermissionFlow(
    permission: Permission,
    controller: PermissionController = checkNotNull(LocalPermissionController.current) {
        "No PermissionController: provide one through LocalPermissionController, or pass it."
    },
    onOpenSettings: () -> Unit = controller::openAppSettings,
    onAnswer: (PermissionStatus) -> Unit = {},
): PermissionFlow {
    val scope = rememberCoroutineScope()
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val currentOnAnswer by rememberUpdatedState(onAnswer)
    fun flow(prompt: PermissionPrompt?) = PermissionFlow(
        controller, permission, scope, prompt, { currentOnOpenSettings() }, { currentOnAnswer(it) },
    )
    return rememberSaveable(
        permission,
        controller,
        saver = Saver(
            save = { it.prompt?.name.orEmpty() },
            restore = { name -> flow(PermissionPrompt.entries.firstOrNull { it.name == name }) },
        ),
    ) { flow(null) }
}
