@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.gamecenter

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSError
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.GameKit.GKFriendsAuthorizationStatus
import platform.GameKit.GKFriendsAuthorizationStatusAuthorized
import platform.GameKit.GKFriendsAuthorizationStatusDenied
import platform.GameKit.GKFriendsAuthorizationStatusNotDetermined
import platform.GameKit.GKFriendsAuthorizationStatusRestricted
import platform.GameKit.GKLocalPlayer
import platform.GameKit.loadFriends
import platform.GameKit.loadFriendsAuthorizationStatus
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * Maps Game Center's friends answer to the library's seven statuses.
 *
 * `authorized` is the grant, `denied` the refusal Settings can change, and `restricted` the
 * refusal a parent or profile owns. The cases are matched by name, so the declaration order of the
 * Objective-C enum cannot shift the meaning. A value this version does not know comes from a newer
 * iOS than the SDK it was compiled with; reading it as [PermissionStatus.PermanentlyDenied] is the
 * safe fold and the log line is there to diagnose the day it happens.
 */
internal fun gameCenterFriendsStatusOf(raw: GKFriendsAuthorizationStatus): PermissionStatus =
    when (raw) {
        GKFriendsAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
        GKFriendsAuthorizationStatusRestricted -> PermissionStatus.Restricted
        GKFriendsAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
        GKFriendsAuthorizationStatusAuthorized -> PermissionStatus.Granted
        else -> {
            NSLog(
                "kmp-permission: unknown GKFriendsAuthorizationStatus $raw, " +
                    "reading it as permanently denied",
            )
            PermissionStatus.PermanentlyDenied
        }
    }

/**
 * Game Center friends on iOS 14.5+: `GKLocalPlayer.loadFriendsAuthorizationStatus`.
 *
 * Without a signed-in player there is no friends list to authorize, so the status is
 * [PermissionStatus.Unavailable] and [prompt] does nothing; so is everything below iOS 14.5,
 * where the friends API does not exist. The status is read through the completion handler; a
 * failed read (not a user's refusal) logs and reads [PermissionStatus.NotDetermined], because an
 * error is no answer rather than a permanent denial.
 *
 * Game Center has no separate request method: `loadFriends:` shows the friends prompt the first
 * time, so [prompt] loads the list and lets the controller re-read the status. Both completions
 * hop to the main queue, where the handler lives, and resume exactly once.
 */
internal class GameCenterFriendsIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSGKFriendListUsageDescription")

    override suspend fun status(): PermissionStatus {
        if (!isSupported()) return PermissionStatus.Unavailable
        if (!GKLocalPlayer.local.authenticated) return PermissionStatus.Unavailable

        return suspendCancellableCoroutine { continuation ->
            GKLocalPlayer.local.loadFriendsAuthorizationStatus { raw, error: NSError? ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (!continuation.isActive) return@dispatch_async
                    if (error != null) {
                        NSLog("kmp-permission: Game Center friends status failed: $error")
                        continuation.resume(PermissionStatus.NotDetermined)
                    } else {
                        continuation.resume(gameCenterFriendsStatusOf(raw))
                    }
                }
            }
        }
    }

    override suspend fun prompt() {
        if (!isSupported()) return
        if (!GKLocalPlayer.local.authenticated) return

        // loadFriends: is the friends prompt. Its result is not the permission answer; the
        // controller reads the status afterwards.
        suspendCancellableCoroutine<Unit> { continuation ->
            GKLocalPlayer.local.loadFriends { _, _: NSError? ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/** Whether this process runs an OS that has the Game Center friends authorization (iOS 14.5). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 14; minorVersion = 5; patchVersion = 0 },
    )

internal actual fun gameCenterFriendsHandler(): PermissionHandler = GameCenterFriendsIosHandler()
