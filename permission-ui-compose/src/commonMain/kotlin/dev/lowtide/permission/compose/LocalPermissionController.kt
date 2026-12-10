package dev.lowtide.permission.compose

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import dev.lowtide.permission.PermissionController

/**
 * The [PermissionController] screens ask through. Null until the host provides one.
 *
 * Skeleton: the Compose surface (a remembered permission state, a rationale /
 * go-to-Settings prompt) is still to be designed.
 */
public val LocalPermissionController: ProvidableCompositionLocal<PermissionController?> =
    staticCompositionLocalOf { null }
