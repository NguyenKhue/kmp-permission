@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.alarm

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import swiftPMImport.dev.lowtide.permission.permission.alarm.KPAlarmBridge
import kotlin.coroutines.resume

/**
 * Maps the raw answer of `KPAlarmBridge` to the library's seven statuses.
 *
 * The bridge returns `-1` when AlarmKit is missing (iOS < 26), `0` for `notDetermined`, `1` for
 * `denied` and `2` for `authorized`; AlarmKit has no `restricted` case. Any other value is either
 * the bridge's `@unknown default` or a code a newer bridge added, and reads
 * [PermissionStatus.PermanentlyDenied] with a log line rather than a false grant — Settings stays a
 * way out.
 */
internal fun alarmStatusOf(raw: Long): PermissionStatus = when (raw) {
    -1L -> PermissionStatus.Unavailable
    0L -> PermissionStatus.NotDetermined
    1L -> PermissionStatus.PermanentlyDenied
    2L -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown AlarmKit authorization state $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Alarms on iOS: AlarmKit authorization for scheduling alarms and timers.
 *
 * AlarmKit exists from iOS 26; the bridge reports `-1` below that, so the controller reads
 * [PermissionStatus.Unavailable] and hides the feature. The app declares
 * `NSAlarmKitUsageDescription`; AlarmKit terminates the process when it prompts without one, so the
 * controller checks it before any request.
 */
internal class AlarmIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSAlarmKitUsageDescription")

    override suspend fun status(): PermissionStatus = alarmStatusOf(KPAlarmBridge.status())

    override suspend fun prompt() {
        // AlarmKit answers on an arbitrary queue and may call back twice; the completion hops to
        // the main queue so the continuation is resumed where the controller expects it, and a
        // resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            KPAlarmBridge.request { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

internal actual fun alarmHandler(): PermissionHandler = AlarmIosHandler()
