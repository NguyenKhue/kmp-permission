package dev.lowtide.permission.compose

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import dev.lowtide.permission.PermissionController

/**
 * The [PermissionController] screens ask through, by themselves or with [rememberPermissionFlow].
 * Null until the host provides one.
 */
public val LocalPermissionController: ProvidableCompositionLocal<PermissionController?> =
    staticCompositionLocalOf { null }
