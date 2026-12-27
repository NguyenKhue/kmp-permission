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
 * is only for an app that has to do more than open the page of the permissions it gets.
 */
@Composable
public fun rememberPermissionFlow(
    permission: Permission,
    controller: PermissionController = localPermissionController(),
    explainFirst: Boolean = false,
    onOpenSettings: (List<Permission>) -> Unit = { controller.openSettings(it) },
    onResult: (PermissionResult) -> Unit = {},
): PermissionFlow = rememberPermissionFlow(listOf(permission), controller, explainFirst, onOpenSettings, onResult)

/**
 * A [PermissionFlow] for the few [permissions] that one feature needs, such as the camera and the
 * microphone for a video: one popup to explain them, one system prompt after the other, one result.
 */
@Composable
public fun rememberPermissionFlow(
    permissions: List<Permission>,
    controller: PermissionController = localPermissionController(),
    explainFirst: Boolean = false,
    onOpenSettings: (List<Permission>) -> Unit = { controller.openSettings(it) },
    onResult: (PermissionResult) -> Unit = {},
): PermissionFlow {
    val scope = rememberCoroutineScope()
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val currentOnResult by rememberUpdatedState(onResult)
    fun flow(prompt: PermissionPrompt?) = PermissionFlow(
        controller, permissions, scope, explainFirst, prompt, { currentOnOpenSettings(it) }, { currentOnResult(it) },
    )
    return rememberSaveable(
        permissions,
        controller,
        explainFirst,
        saver = Saver(
            save = { it.prompt.value?.saved(permissions).orEmpty() },
            restore = { saved -> flow(promptOf(saved, permissions)) },
        ),
    ) { flow(null) }
}

@Composable
private fun localPermissionController(): PermissionController =
    checkNotNull(LocalPermissionController.current) {
        "No PermissionController: provide one through LocalPermissionController, or pass it."
    }

/**
 * The kind, then the places in [all] of its permissions, a bar, and those of the waiting ones: a
 * permission itself cannot be saved.
 */
private fun PermissionPrompt.saved(all: List<Permission>): String =
    (listOf(kind.name) + permissions.map(all::indexOf) + "|" + waiting.map(all::indexOf)).joinToString(" ")

private fun promptOf(saved: String, all: List<Permission>): PermissionPrompt? {
    val parts = saved.split(" ")
    val kind = PermissionPrompt.Kind.entries.firstOrNull { it.name == parts.first() } ?: return null
    fun at(places: List<String>) = places.mapNotNull { all.getOrNull(it.toInt()) }
    val places = parts.drop(1)
    return PermissionPrompt(kind, at(places.takeWhile { it != "|" }), waiting = at(places.dropWhile { it != "|" }.drop(1)))
}
