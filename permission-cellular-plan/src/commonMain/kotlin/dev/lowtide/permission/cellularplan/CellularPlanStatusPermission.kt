package dev.lowtide.permission.cellularplan

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The cellular-plan status permission, as the app asks for it: reading one phone number's plan.
 *
 * A class rather than an object because the answer is per phone number: the app names the line it
 * asks about. Values compare by the number, and a blank number is a programming error (the
 * constructor throws). Keep the instance in a `val` and reuse it; the handler is built once per
 * instance.
 *
 * iOS 27+: `CTCellularPlanStatus.getAuthorizationStatusForPhoneNumber`, asked with
 * `requestAuthorizationForPhoneNumber`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `notAuthorized` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted], and `notSupported` — the line has no
 * cellular plan, or the device cannot report one — reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 27 the
 * status API does not exist, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. The app must carry the entitlement
 * Apple issues for cellular-plan status; no `Info.plist` key is involved.
 *
 * Android: the platform exposes no cellular-plan status permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public class CellularPlanStatusPermission(
    public val phoneNumber: String,
) : Permission {

    init {
        require(phoneNumber.isNotBlank()) {
            "CellularPlanStatusPermission needs a phone number: the status is per line, so a " +
                "blank number has nothing to ask about."
        }
    }

    @PermissionModuleApi
    override val handler: PermissionHandler = cellularPlanStatusHandler(phoneNumber)

    override fun equals(other: Any?): Boolean =
        other is CellularPlanStatusPermission && other.phoneNumber == phoneNumber

    override fun hashCode(): Int = phoneNumber.hashCode()

    override fun toString(): String = "CellularPlanStatusPermission(phoneNumber=$phoneNumber)"
}

/**
 * The platform implementation of [CellularPlanStatusPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the class itself stays a plain `commonMain` class.
 */
internal expect fun cellularPlanStatusHandler(phoneNumber: String): PermissionHandler
