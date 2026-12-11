package dev.lowtide.permission.homekit

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.HomeKit.HMHomeManagerAuthorizationStatusAuthorized
import platform.HomeKit.HMHomeManagerAuthorizationStatusDetermined
import platform.HomeKit.HMHomeManagerAuthorizationStatusRestricted

/** The HomeKit bitmask mapping of the HomeKit handler, without a home manager. */
class HomeKitPermissionHandlerIosTest {

    @Test
    fun no_bits_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        homeKitStatusOf(0uL),
    )

    @Test
    fun determined_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        homeKitStatusOf(HMHomeManagerAuthorizationStatusDetermined),
    )

    @Test
    fun determined_and_authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        homeKitStatusOf(
            HMHomeManagerAuthorizationStatusDetermined or
                HMHomeManagerAuthorizationStatusAuthorized,
        ),
    )

    @Test
    fun determined_and_restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        homeKitStatusOf(
            HMHomeManagerAuthorizationStatusDetermined or
                HMHomeManagerAuthorizationStatusRestricted,
        ),
    )
}
