package dev.lowtide.permission.siri

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.Intents.INSiriAuthorizationStatusAuthorized
import platform.Intents.INSiriAuthorizationStatusDenied
import platform.Intents.INSiriAuthorizationStatusNotDetermined
import platform.Intents.INSiriAuthorizationStatusRestricted

/** The Intents Siri mapping of the Siri handler, without asking the framework anything. */
class SiriPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        siriStatusOf(INSiriAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        siriStatusOf(INSiriAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        siriStatusOf(INSiriAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        siriStatusOf(INSiriAuthorizationStatusAuthorized),
    )
}
