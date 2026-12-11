package dev.lowtide.permission.workout

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The raw-code mapping of the WorkoutKit bridge, without scheduling a workout. */
class WorkoutSchedulerPermissionHandlerIosTest {

    @Test
    fun unavailable_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        workoutStatusOf(-1),
    )

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        workoutStatusOf(0),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        workoutStatusOf(1),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        workoutStatusOf(2),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        workoutStatusOf(3),
    )

    @Test
    fun unknown_bridge_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        workoutStatusOf(4),
    )

    @Test
    fun arbitrary_positive_code_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        workoutStatusOf(99),
    )
}
