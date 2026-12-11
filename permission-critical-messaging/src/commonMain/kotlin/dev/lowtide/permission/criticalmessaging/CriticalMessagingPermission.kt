package dev.lowtide.permission.criticalmessaging

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The critical-messaging permission, as the app asks for it: authorization to send critical SMS
 * messages to this set of recipients.
 *
 * A class rather than an object because the Critical Messaging API authorizes per recipient: the
 * system shows an alert for each phone number, and a later request replaces the set. [recipients]
 * are phone numbers in E.164 form (`+15551234567`); the list must not be empty and duplicate
 * numbers collapse into one alert. Values compare by the list, and the handler is built once per
 * instance, so keep the instance in a `val` and reuse it.
 *
 * iOS 18.2 and later: `MSCriticalSMSMessenger.checkAuthorizationStatus(for:)`, asked with
 * `requestAuthorization(for:)`; both are `async throws`. The status is the aggregate the API
 * reports per recipient: every recipient `approved` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], any recipient `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], and every other mix — including
 * `unknown` — reads [dev.lowtide.permission.PermissionStatus.NotDetermined], because the user has
 * not answered for every recipient yet and the alert can still appear. The API has no `restricted`
 * answer. Below iOS 18.2, and on a device whose carrier or region does not offer critical
 * messaging, the status is [dev.lowtide.permission.PermissionStatus.Unavailable]; a call that
 * throws (no entitlement, too many recipients, no cellular service) also reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable], because no honest status can be read.
 *
 * The app declares `NSCriticalMessagingUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw before the first alert. It must also be approved for
 * Apple's Critical Messaging API, and its provisioning profile must carry the entitlement
 * `com.apple.developer.messages.critical-messaging`; without it every `MSCriticalSMSMessenger` call
 * throws, which the module reads as
 * [dev.lowtide.permission.PermissionStatus.Unavailable].
 *
 * Android: [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing,
 * and the app declares no permission for it. Android has no critical-messaging API; `SEND_SMS` is
 * a runtime permission this library does not model.
 *
 * An app that uses this module must run
 * `XCODEPROJ_PATH=… ./gradlew :permission-critical-messaging:integrateLinkagePackage` once and
 * commit the Xcode project changes: the iOS handler calls Messages through a Swift package, and
 * SwiftPM import is an Alpha feature in Kotlin 2.5.
 */
public class CriticalMessagingPermission(
    public val recipients: List<String>,
) : Permission {

    init {
        require(recipients.isNotEmpty()) {
            "CriticalMessagingPermission needs at least one recipient: the API authorizes per " +
                "phone number and has nothing to ask for without one."
        }
        require(recipients.none { it.isBlank() }) {
            "CriticalMessagingPermission recipients must be phone numbers, not blank strings."
        }
    }

    @PermissionModuleApi
    override val handler: PermissionHandler = criticalMessagingHandler(recipients)

    override fun equals(other: Any?): Boolean =
        other is CriticalMessagingPermission && other.recipients == recipients

    override fun hashCode(): Int = recipients.hashCode()

    override fun toString(): String = "CriticalMessagingPermission(recipients=$recipients)"
}

/**
 * The platform implementation of [CriticalMessagingPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the permission itself stays a plain `commonMain` class.
 */
internal expect fun criticalMessagingHandler(recipients: List<String>): PermissionHandler
