@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.safety

import dev.lowtide.permission.PermissionStatus
import platform.Foundation.NSLog

// `SAAuthorizationStatus` raw values (SAAuthorizationStatus.h). Spelled out here because the
// Kotlin/Native SafetyKit bindings exist only for devices (`ios_arm64`): the simulator klib is
// empty, so this shared source set cannot name the framework's constants.
internal const val STATUS_NOT_DETERMINED: Long = 0
internal const val STATUS_DENIED: Long = 1
internal const val STATUS_AUTHORIZED: Long = 2

/**
 * Maps SafetyKit's answer to the library's seven statuses.
 *
 * SafetyKit has no restricted state: a guard or profile that blocks Crash Detection reports
 * `denied`, which is [PermissionStatus.PermanentlyDenied] like any other refusal. The constants
 * are integers, so a value this version does not know can arrive at runtime; it is logged and
 * reads [PermissionStatus.PermanentlyDenied], never a false grant.
 */
internal fun crashDetectionStatusOf(raw: Long): PermissionStatus = when (raw) {
    STATUS_NOT_DETERMINED -> PermissionStatus.NotDetermined
    STATUS_DENIED -> PermissionStatus.PermanentlyDenied
    STATUS_AUTHORIZED -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown SAAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

