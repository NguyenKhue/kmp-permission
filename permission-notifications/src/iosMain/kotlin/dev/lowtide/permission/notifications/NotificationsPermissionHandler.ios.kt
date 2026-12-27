@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.notifications

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.cinterop.cValue
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatus
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNNotificationSettings
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/** What a request asks for: a notification with a banner, a badge and a sound. */
private val NotificationOptions: ULong =
    UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound

/**
 * Maps the notification center's authorization status to the library's seven statuses.
 *
 * Provisional and ephemeral grants are [PermissionStatus.Limited] with
 * [LimitedReason.ProvisionalNotifications]: the app can post notifications, but quietly and without
 * the user having seen a prompt, which is exactly "partial access with an upgrade path". Apple's
 * newer cases read as permanently denied and log, like the other handlers.
 */
internal fun notificationsStatusOf(raw: UNAuthorizationStatus): PermissionStatus = when (raw) {
    UNAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    UNAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    UNAuthorizationStatusAuthorized -> PermissionStatus.Granted
    UNAuthorizationStatusProvisional,
    UNAuthorizationStatusEphemeral ->
        PermissionStatus.Limited(LimitedReason.ProvisionalNotifications)
    else -> {
        NSLog("kmp-permission: unknown UNAuthorizationStatus $raw, reading it as permanently denied")
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Notifications on iOS: the notification center's settings and its own prompt.
 *
 * There is no Info.plist key. A provisional grant is the interesting case: the app already posts
 * quietly, but no prompt has been shown, so a request still has something to ask for.
 */
internal class NotificationsIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    /** The page of the app's notifications, which Settings has from iOS 16. */
    override val settingsUrl: String?
        get() = if (hasNotificationPage()) UIApplicationOpenNotificationSettingsURLString else null

    override fun canPrompt(current: PermissionStatus): Boolean =
        current == PermissionStatus.NotDetermined ||
            current == PermissionStatus.Limited(LimitedReason.ProvisionalNotifications)

    override suspend fun status(): PermissionStatus {
        val settings = awaitSettings()
        return notificationsStatusOf(
            settings?.authorizationStatus ?: UNAuthorizationStatusNotDetermined,
        )
    }

    override suspend fun prompt() {
        // The Boolean only says "did the request go through", not what the user chose, so the
        // controller re-reads the status; a repeated or late callback is dropped.
        suspendCancellableCoroutine<Unit> { continuation ->
            UNUserNotificationCenter.currentNotificationCenter()
                .requestAuthorizationWithOptions(NotificationOptions) { _, _ ->
                    if (continuation.isActive) continuation.resume(Unit)
                }
        }
    }

    /**
     * The notification center's current settings. The completion's parameter is nullable in the
     * Objective-C header, so a null answer is read as [PermissionStatus.NotDetermined] rather than
     * trusted to never happen.
     */
    private suspend fun awaitSettings(): UNNotificationSettings? =
        suspendCancellableCoroutine { continuation ->
            UNUserNotificationCenter.currentNotificationCenter()
                .getNotificationSettingsWithCompletionHandler { settings ->
                    if (continuation.isActive) continuation.resume(settings)
                }
        }
}

private fun hasNotificationPage(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 16; minorVersion = 0; patchVersion = 0 },
    )

internal actual fun notificationsHandler(): PermissionHandler = NotificationsIosHandler()
