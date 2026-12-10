package dev.lowtide.permission.notifications

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The notifications permission, as the app asks for it.
 *
 * Android: `android.permission.POST_NOTIFICATIONS` on API 33 and later; below 33 there is no runtime
 * prompt, so the status comes from `NotificationManagerCompat.areNotificationsEnabled()` alone and
 * only the Settings app can change it. A user who turns notifications off in Settings reads as not
 * granted on every API level, even while the permission itself is granted.
 *
 * iOS: `UNUserNotificationCenter` authorization settings. A provisional or ephemeral grant reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.ProvisionalNotifications] — the app posts quietly, and a
 * request still shows the full prompt. Notifications have no Info.plist key.
 *
 * On Android the app must declare `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />`
 * itself; a missing declaration makes `PermissionController.request` throw on API 33 and later.
 */
public object NotificationsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = notificationsHandler()
}

/**
 * The platform implementation of [NotificationsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun notificationsHandler(): PermissionHandler
