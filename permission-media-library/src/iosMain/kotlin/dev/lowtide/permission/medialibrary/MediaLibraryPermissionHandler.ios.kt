@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.medialibrary

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.MediaPlayer.MPMediaLibrary
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusAuthorized
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusDenied
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusNotDetermined
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusRestricted
import kotlin.coroutines.resume

/**
 * Maps MediaPlayer's answer to the library's seven statuses.
 *
 * The enum declares `denied` before `restricted`, which is unusual among Apple's frameworks, so the
 * cases are matched by name rather than by their numeric order. A value this version does not know
 * comes from a newer iOS than the SDK it was compiled with; reading it as
 * [PermissionStatus.PermanentlyDenied] is the safe fold and the log line is there to diagnose the
 * day it happens.
 */
internal fun mediaLibraryStatusOf(raw: Long): PermissionStatus = when (raw) {
    MPMediaLibraryAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    MPMediaLibraryAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    MPMediaLibraryAuthorizationStatusRestricted -> PermissionStatus.Restricted
    MPMediaLibraryAuthorizationStatusAuthorized -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown MPMediaLibraryAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Media library on iOS: `MPMediaLibrary` authorization for the music library.
 *
 * `NSAppleMusicUsageDescription` is the key Apple requires for it, even though the framework talks
 * about the whole media library rather than only Apple Music.
 */
internal class MediaLibraryIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSAppleMusicUsageDescription")

    override suspend fun status(): PermissionStatus =
        mediaLibraryStatusOf(MPMediaLibrary.authorizationStatus())

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            MPMediaLibrary.requestAuthorization { _: Long ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun mediaLibraryHandler(): PermissionHandler = MediaLibraryIosHandler()
