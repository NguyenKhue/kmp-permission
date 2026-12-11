@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.photos

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAccessLevelReadWrite
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusDenied
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHAuthorizationStatusRestricted
import platform.Photos.PHPhotoLibrary
import kotlin.coroutines.resume

/**
 * Maps Photos' answer to the library's seven statuses.
 *
 * `limited` is the partial state with an upgrade path, so it is
 * [PermissionStatus.Limited] with [LimitedReason.SelectedPhotos], not a grant. A value this
 * version does not know comes from a newer iOS than the SDK it was compiled with; reading it as
 * [PermissionStatus.PermanentlyDenied] is the safe fold and the log line is there to diagnose the
 * day it happens.
 */
internal fun photosStatusOf(raw: Long): PermissionStatus = when (raw) {
    PHAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    PHAuthorizationStatusRestricted -> PermissionStatus.Restricted
    PHAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    PHAuthorizationStatusAuthorized -> PermissionStatus.Granted
    PHAuthorizationStatusLimited -> PermissionStatus.Limited(LimitedReason.SelectedPhotos)
    else -> {
        NSLog(
            "kmp-permission: unknown PHAuthorizationStatus $raw, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Photos on iOS: `PHPhotoLibrary` authorization for the read-write access level.
 *
 * Read-write rather than add-only is what a photo library browser asks for, and it is the level
 * whose `limited` answer means "the user selected some photos". A limited grant does not prompt
 * again: the app would have to open the limited-library picker, which this library leaves to the
 * app.
 */
internal class PhotosIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSPhotoLibraryUsageDescription")

    override suspend fun status(): PermissionStatus =
        photosStatusOf(PHPhotoLibrary.authorizationStatusForAccessLevel(PHAccessLevelReadWrite))

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelReadWrite) { _: Long ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun photosHandler(): PermissionHandler = PhotosIosHandler()

/**
 * Media location on iOS: the same `PHPhotoLibrary` authorization as [PhotosPermission].
 *
 * iOS has no separate permission for a photo's location metadata: it arrives with the read-write
 * library grant. A new instance is used so a prompt on one object does not share state with the
 * other; the mapping and the purpose string are [PhotosIosHandler]'s.
 */
internal actual fun mediaLocationHandler(): PermissionHandler = PhotosIosHandler()

/**
 * Add-only photos on iOS: `PHPhotoLibrary` authorization for the add-only access level.
 *
 * The add-only level is what a "save this image" app asks for: it never exposes the library, so it
 * only answers `authorized`, `denied`, `restricted` or `notDetermined` — `limited` is not one of
 * its outcomes. The mapping is [photosStatusOf] again, and the purpose string is
 * `NSPhotoLibraryAddUsageDescription` rather than the read-write key.
 */
internal class PhotosAddOnlyIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> =
        listOf("NSPhotoLibraryAddUsageDescription")

    override suspend fun status(): PermissionStatus =
        photosStatusOf(PHPhotoLibrary.authorizationStatusForAccessLevel(PHAccessLevelAddOnly))

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { _: Long ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun photosAddOnlyHandler(): PermissionHandler = PhotosAddOnlyIosHandler()
