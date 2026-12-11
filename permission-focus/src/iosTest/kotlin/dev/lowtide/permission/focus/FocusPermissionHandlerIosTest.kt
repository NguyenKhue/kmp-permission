package dev.lowtide.permission.focus

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.Intents.INFocusStatusAuthorizationStatusAuthorized
import platform.Intents.INFocusStatusAuthorizationStatusDenied
import platform.Intents.INFocusStatusAuthorizationStatusNotDetermined
import platform.Intents.INFocusStatusAuthorizationStatusRestricted

/** The Intents Focus mapping of the Focus handler, without asking the framework anything. */
class FocusPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        focusStatusOf(INFocusStatusAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        focusStatusOf(INFocusStatusAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        focusStatusOf(INFocusStatusAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        focusStatusOf(INFocusStatusAuthorizationStatusAuthorized),
    )
}
