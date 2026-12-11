package dev.lowtide.permission.location

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The precise-location prompt rule, without a location manager. */
class PreciseLocationPermissionHandlerIosTest {

    private val handler = PreciseLocationIosHandler(purposeKey = "precise_location")

    @Test
    fun not_determined_can_prompt_when_in_use() {
        assertTrue(handler.canPrompt(PermissionStatus.NotDetermined))
    }

    @Test
    fun approximate_accuracy_can_prompt_the_upgrade() {
        assertTrue(
            handler.canPrompt(PermissionStatus.Limited(LimitedReason.ApproximateLocation)),
        )
    }

    @Test
    fun already_precise_cannot_prompt_again() {
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
    }

    @Test
    fun another_partial_grant_cannot_prompt_the_accuracy_upgrade() {
        assertFalse(
            handler.canPrompt(PermissionStatus.Limited(LimitedReason.ForegroundLocationOnly)),
        )
    }

    @Test
    fun a_refusal_cannot_prompt() {
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
        assertFalse(handler.canPrompt(PermissionStatus.Restricted))
    }

    @Test
    fun two_instances_with_the_same_purpose_key_are_equal() {
        assertEquals(
            PreciseLocationPermission(purposeKey = "precise_location"),
            PreciseLocationPermission(purposeKey = "precise_location"),
        )
    }
}
