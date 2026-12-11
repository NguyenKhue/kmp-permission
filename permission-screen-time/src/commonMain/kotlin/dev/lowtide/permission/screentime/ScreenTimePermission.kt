package dev.lowtide.permission.screentime

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * Whose Screen Time authorization a [ScreenTimePermission] asks for.
 *
 * FamilyControls authorizes the device for one member at a time and the request names the member,
 * so the member is part of the permission an app asks for even though the status read is the same
 * for both.
 */
public enum class ScreenTimeMember {

    /** The person using this device, authorizing their own Screen Time data. */
    Individual,

    /** A child in the app's Family Sharing group, authorizing on the guardian's device. */
    Child,
}

/**
 * The Screen Time permission, as the app asks for it: FamilyControls authorization for one member.
 *
 * A class rather than an object because `AuthorizationCenter.requestAuthorization(for:)` takes the
 * member, and the app decides whether it asks for the person using the device or for a child.
 * Values compare by [member], and the handler is built once per instance, so keep the instance in
 * a `val` and reuse it.
 *
 * iOS 15 and later reads `AuthorizationCenter.shared.authorizationStatus`: `approved` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined], and `approvedWithDataAccess` (iOS 26.4)
 * reads [dev.lowtide.permission.PermissionStatus.Granted]; a case from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. The status is the
 * same for [ScreenTimeMember.Individual] and [ScreenTimeMember.Child]: FamilyControls stores one
 * authorization per member on the device, and only the request names which one it means. Asking
 * needs iOS 16 (`requestAuthorization(for:)`); on iOS 15 the status reads and a request reports
 * unavailable without showing anything. Below iOS 15 the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable].
 *
 * There is no `Info.plist` usage key for Screen Time. The app must enable the Family Controls
 * capability in Xcode, which adds the entitlement `com.apple.developer.family-controls`; the
 * entitlement is granted by request from Apple, and a signed build without it cannot show the
 * prompt. Reading the screen-time data itself (rather than only authorizing) needs
 * `com.apple.developer.family-controls.app-and-website-usage`.
 *
 * Android: [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing,
 * and the app declares no permission for it. Android's Screen Time equivalent is Digital
 * Wellbeing / the `UsageStatsManager` special access, which this library does not model as a
 * [dev.lowtide.permission.Permission].
 *
 * An app that uses this module must run
 * `XCODEPROJ_PATH=… ./gradlew :permission-screen-time:integrateLinkagePackage` once and commit the
 * Xcode project changes: the iOS handler calls FamilyControls through a Swift package, and SwiftPM
 * import is an Alpha feature in Kotlin 2.5.
 */
public class ScreenTimePermission(
    public val member: ScreenTimeMember,
) : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = screenTimeHandler(member)

    override fun equals(other: Any?): Boolean =
        other is ScreenTimePermission && other.member == member

    override fun hashCode(): Int = member.hashCode()

    override fun toString(): String = "ScreenTimePermission(member=$member)"
}

/**
 * The platform implementation of [ScreenTimePermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the permission itself stays a plain `commonMain` class.
 */
internal expect fun screenTimeHandler(member: ScreenTimeMember): PermissionHandler
