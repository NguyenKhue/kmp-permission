@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.screentime

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import swiftPMImport.dev.lowtide.permission.permission.screen.time.KPScreenTimeBridge
import kotlin.coroutines.resume

/**
 * Maps the raw answer of `KPScreenTimeBridge` to the library's seven statuses.
 *
 * The bridge returns `-1` when FamilyControls is missing (iOS < 15) or the request needs iOS 16,
 * `0` for `notDetermined`, `1` for `denied`, `2` for `approved` and `3` for
 * `approvedWithDataAccess` (iOS 26.4). Both grants read [PermissionStatus.Granted]. Any other
 * value is a status a newer SDK added and reads [PermissionStatus.PermanentlyDenied] with a log
 * line rather than a false grant.
 */
internal fun screenTimeStatusOf(raw: Long): PermissionStatus = when (raw) {
    -1L -> PermissionStatus.Unavailable
    0L -> PermissionStatus.NotDetermined
    1L -> PermissionStatus.PermanentlyDenied
    2L, 3L -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown FamilyControls authorization status $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Screen Time on iOS: FamilyControls authorization for one member.
 *
 * `authorizationStatus` is a plain property, but the prompt is `requestAuthorization(for:)`, so
 * only [prompt] suspends on the bridge. FamilyControls has no `Info.plist` purpose string; the app
 * needs the `com.apple.developer.family-controls` entitlement instead.
 */
internal class ScreenTimeIosHandler(
    private val member: ScreenTimeMember,
) : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = screenTimeStatusOf(KPScreenTimeBridge.status())

    override suspend fun prompt() {
        // FamilyControls reports on an arbitrary queue and may report twice; the callback hops to
        // the main queue so the continuation is resumed where the controller expects it, and a
        // resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            KPScreenTimeBridge.requestForMember(member.bridgeCode) { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/**
 * FamilyControls' own member codes: `FamilyControlsMember.child` is `0` and `.individual` is `1`.
 */
private val ScreenTimeMember.bridgeCode: Long
    get() = when (this) {
        ScreenTimeMember.Child -> 0L
        ScreenTimeMember.Individual -> 1L
    }

internal actual fun screenTimeHandler(member: ScreenTimeMember): PermissionHandler =
    ScreenTimeIosHandler(member)
