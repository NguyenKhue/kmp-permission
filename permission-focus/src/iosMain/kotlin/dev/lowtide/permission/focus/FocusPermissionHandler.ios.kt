@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.focus

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.Intents.INFocusStatusAuthorizationStatus
import platform.Intents.INFocusStatusAuthorizationStatusAuthorized
import platform.Intents.INFocusStatusAuthorizationStatusDenied
import platform.Intents.INFocusStatusAuthorizationStatusNotDetermined
import platform.Intents.INFocusStatusAuthorizationStatusRestricted
import platform.Intents.INFocusStatusCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * Maps Intents' Focus answer to the library's seven statuses.
 *
 * `authorized` is the grant, `denied` the refusal Settings can change, and `restricted` the refusal
 * a parent or profile owns. The cases are matched by name, so the declaration order of the
 * Objective-C enum cannot shift the meaning. A value this version does not know comes from a newer
 * iOS than the SDK it was compiled with; reading it as [PermissionStatus.PermanentlyDenied] is the
 * safe fold and the log line is there to diagnose the day it happens.
 */
@Suppress("REDUNDANT_ELSE_IN_WHEN") // needed by the shared iOS metadata compile, redundant per target
internal fun focusStatusOf(raw: INFocusStatusAuthorizationStatus): PermissionStatus = when (raw) {
    INFocusStatusAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    INFocusStatusAuthorizationStatusRestricted -> PermissionStatus.Restricted
    INFocusStatusAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    INFocusStatusAuthorizationStatusAuthorized -> PermissionStatus.Granted
    // The shared iOS source set sees the platform enum as open, so it needs this branch; a case
    // from a newer SDK would land here too, and folds like every other handler.
    else -> {
        NSLog(
            "kmp-permission: unknown INFocusStatusAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Focus status on iOS 15+: `INFocusStatusCenter` (Objective-C
 * `+[INFocusStatusCenter defaultCenter]`, `-[INFocusStatusCenter authorizationStatus]` and
 * `-[INFocusStatusCenter requestAuthorizationWithCompletionHandler:]`).
 *
 * The framework arrived in iOS 15; below it there is no class to ask, so the status is
 * [PermissionStatus.Unavailable] and [prompt] does nothing. The capability is Communication
 * Notifications — the `com.apple.developer.usernotifications.communication` entitlement — as well
 * as `NSFocusStatusUsageDescription`. Without the entitlement the request fails without a prompt
 * and the status keeps reading what the OS reports rather than a state this module would invent.
 */
internal class FocusIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSFocusStatusUsageDescription")

    override suspend fun status(): PermissionStatus =
        if (!isSupported()) {
            PermissionStatus.Unavailable
        } else {
            runCatching {
                focusStatusOf(INFocusStatusCenter.defaultCenter.authorizationStatus)
            }.getOrElse { error ->
                NSLog(
                    "kmp-permission: unknown INFocusStatusAuthorizationStatus, " +
                        "reading it as permanently denied: $error",
                )
                PermissionStatus.PermanentlyDenied
            }
        }

    override suspend fun prompt() {
        // Below iOS 15 there is nothing to ask, and no completion would ever arrive.
        if (!isSupported()) return

        // The completion may arrive on any queue and may arrive twice; it hops to the main queue,
        // where the handler lives, and resumes the continuation once. A resume after cancellation
        // is dropped instead of crashing.
        val center = INFocusStatusCenter.defaultCenter
        suspendCancellableCoroutine<Unit> { continuation ->
            center.requestAuthorizationWithCompletionHandler { _: INFocusStatusAuthorizationStatus ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/** Whether this process runs an OS that has `INFocusStatusCenter` (iOS 15 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 15; minorVersion = 0; patchVersion = 0 },
    )

internal actual fun focusHandler(): PermissionHandler = FocusIosHandler()
