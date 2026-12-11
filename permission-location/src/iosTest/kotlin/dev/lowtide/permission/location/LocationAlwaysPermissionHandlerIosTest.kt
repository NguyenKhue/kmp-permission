package dev.lowtide.permission.location

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted

/** The Always mapping and the once-per-process prompt rule, without a location manager. */
class LocationAlwaysPermissionHandlerIosTest {

    @BeforeTest
    fun resetAlwaysAsked() {
        LocationAlwaysAsked.asked = false
    }

    @AfterTest
    fun clearAlwaysAsked() {
        LocationAlwaysAsked.asked = false
    }

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        locationAlwaysStatusOf(kCLAuthorizationStatusNotDetermined),
    )

    @Test
    fun when_in_use_reads_limited_foreground() = assertEquals(
        PermissionStatus.Limited(LimitedReason.ForegroundLocationOnly),
        locationAlwaysStatusOf(kCLAuthorizationStatusAuthorizedWhenInUse),
    )

    @Test
    fun always_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        locationAlwaysStatusOf(kCLAuthorizationStatusAuthorizedAlways),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        locationAlwaysStatusOf(kCLAuthorizationStatusDenied),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        locationAlwaysStatusOf(kCLAuthorizationStatusRestricted),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        locationAlwaysStatusOf(99),
    )

    @Test
    fun can_prompt_foreground_only_once_per_process() {
        val handler = LocationAlwaysIosHandler()
        val foregroundOnly = PermissionStatus.Limited(LimitedReason.ForegroundLocationOnly)

        // Before anything: the foreground prompt can still show.
        assertTrue(handler.canPrompt(PermissionStatus.NotDetermined))
        // Foreground is held and this process has not asked for Always yet.
        assertTrue(handler.canPrompt(foregroundOnly))

        // The step-2 prompt sets the process flag before it requests; iOS shows the Always upgrade
        // once per launch, so a repeat request would wait for a callback that never comes.
        LocationAlwaysAsked.asked = true

        assertFalse(handler.canPrompt(foregroundOnly))
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
    }
}
