package dev.lowtide.permission.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionFlow
import dev.lowtide.permission.PermissionPrompt
import dev.lowtide.permission.PermissionResult

/**
 * A [PermissionFlow] for [permission] that lives as long as this place in the composition.
 *
 * Collect its `prompt` as state and show the app's popup while it is not null. An open popup
 * survives a rotation, and its run still ends in [onResult]. The result of a system prompt that is
 * up during a rotation is lost with the old screen; a request that has to outlive the screen
 * belongs to a [PermissionFlow] in a ViewModel's scope.
 *
 * With [explainFirst] the app's own popup also comes before the very first system prompt. That is
 * one tap more, but the user knows the reason, and a "not now" there costs none of the few times
 * the system asks. Leave it off where the screen itself already gives the reason.
 *
 * [controller] is the one the host provided through [LocalPermissionController]. [onOpenSettings]
 * is only for an app that has to do more than open the page where [permission] can be changed.
 */
@Composable
public fun rememberPermissionFlow(
    permission: Permission,
    controller: PermissionController = checkNotNull(LocalPermissionController.current) {
        "No PermissionController: provide one through LocalPermissionController, or pass it."
    },
    explainFirst: Boolean = false,
    onOpenSettings: () -> Unit = { controller.openSettings(permission) },
    onResult: (PermissionResult) -> Unit = {},
): PermissionFlow {
    val scope = rememberCoroutineScope()
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val currentOnResult by rememberUpdatedState(onResult)
    fun flow(prompt: PermissionPrompt?) = PermissionFlow(
        controller, permission, scope, explainFirst, prompt, { currentOnOpenSettings() }, { currentOnResult(it) },
    )
    return rememberSaveable(
        permission,
        controller,
        explainFirst,
        saver = Saver(
            save = { it.prompt.value?.name.orEmpty() },
            restore = { name -> flow(PermissionPrompt.entries.firstOrNull { it.name == name }) },
        ),
    ) { flow(null) }
}
