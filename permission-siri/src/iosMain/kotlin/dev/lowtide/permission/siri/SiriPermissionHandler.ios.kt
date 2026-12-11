@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.siri

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Intents.INPreferences
import platform.Intents.INSiriAuthorizationStatus
import platform.Intents.INSiriAuthorizationStatusAuthorized
import platform.Intents.INSiriAuthorizationStatusDenied
import platform.Intents.INSiriAuthorizationStatusNotDetermined
import platform.Intents.INSiriAuthorizationStatusRestricted
import kotlin.coroutines.resume

/**
 * Maps Intents' Siri answer to the library's seven statuses.
 *
 * `authorized` is the grant, `denied` the refusal Settings can change, and `restricted` the refusal
 * a parent or profile owns. The cases are matched by name, so the declaration order of the
 * Objective-C enum cannot shift the meaning. A value this version does not know comes from a newer
 * iOS than the SDK it was compiled with; reading it as [PermissionStatus.PermanentlyDenied] is the
 * safe fold and the log line is there to diagnose the day it happens.
 */
@Suppress("REDUNDANT_ELSE_IN_WHEN") // needed by the shared iOS metadata compile, redundant per target
internal fun siriStatusOf(raw: INSiriAuthorizationStatus): PermissionStatus = when (raw) {
    INSiriAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    INSiriAuthorizationStatusRestricted -> PermissionStatus.Restricted
    INSiriAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    INSiriAuthorizationStatusAuthorized -> PermissionStatus.Granted
    // The shared iOS source set sees the platform enum as open, so it needs this branch; a case
    // from a newer SDK would land here too, and folds like every other handler.
    else -> {
        NSLog(
            "kmp-permission: unknown INSiriAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Siri on iOS: `INPreferences` Siri authorization (Objective-C `+[INPreferences
 * siriAuthorizationStatus]` and `+[INPreferences requestSiriAuthorization:]`).
 *
 * The framework needs the Siri capability — the `com.apple.developer.siri` entitlement — as
 * well as `NSSiriUsageDescription`. Without the entitlement the status keeps reading
 * `notDetermined` and the request fails without a prompt; the handler still reports whatever the
 * OS says rather than inventing a state it cannot observe.
 */
internal class SiriIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSSiriUsageDescription")

    override suspend fun status(): PermissionStatus = runCatching {
        siriStatusOf(INPreferences.siriAuthorizationStatus())
    }.getOrElse { error ->
        NSLog(
            "kmp-permission: unknown INSiriAuthorizationStatus, " +
                "reading it as permanently denied: $error",
        )
        PermissionStatus.PermanentlyDenied
    }

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is resumed
        // once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            INPreferences.requestSiriAuthorization { _: INSiriAuthorizationStatus ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun siriHandler(): PermissionHandler = SiriIosHandler()
