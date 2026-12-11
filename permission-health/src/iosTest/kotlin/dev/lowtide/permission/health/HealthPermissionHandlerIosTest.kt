package dev.lowtide.permission.health

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import platform.HealthKit.HKAuthorizationRequestStatusShouldRequest
import platform.HealthKit.HKAuthorizationRequestStatusUnnecessary
import platform.HealthKit.HKAuthorizationRequestStatusUnknown
import platform.HealthKit.HKAuthorizationStatusSharingAuthorized
import platform.HealthKit.HKAuthorizationStatusSharingDenied
import platform.HealthKit.HKAuthorizationStatusNotDetermined
import platform.HealthKit.HKQuantityTypeIdentifierBloodPressureDiastolic
import platform.HealthKit.HKQuantityTypeIdentifierBloodPressureSystolic

/** The Health permission's pure iOS pieces: the status mapping and the type mapping. */
class HealthPermissionHandlerIosTest {

    @Test
    fun should_request_reads_not_determined() {
        assertEquals(
            PermissionStatus.NotDetermined,
            healthStatusOf(
                requestStatus = HKAuthorizationRequestStatusShouldRequest,
                writeStatuses = emptyList(),
                hasWrite = false,
            ),
        )
    }

    @Test
    fun unknown_request_status_reads_not_determined() {
        assertEquals(
            PermissionStatus.NotDetermined,
            healthStatusOf(
                requestStatus = HKAuthorizationRequestStatusUnknown,
                writeStatuses = listOf(HKAuthorizationStatusSharingDenied),
                hasWrite = true,
            ),
        )
    }

    @Test
    fun answered_request_without_write_is_granted() {
        // iOS hides a read refusal, so there is nothing left to distinguish.
        assertEquals(
            PermissionStatus.Granted,
            healthStatusOf(
                requestStatus = HKAuthorizationRequestStatusUnnecessary,
                writeStatuses = emptyList(),
                hasWrite = false,
            ),
        )
    }

    @Test
    fun answered_request_with_every_write_authorized_is_granted() {
        assertEquals(
            PermissionStatus.Granted,
            healthStatusOf(
                requestStatus = HKAuthorizationRequestStatusUnnecessary,
                writeStatuses = listOf(
                    HKAuthorizationStatusSharingAuthorized,
                    HKAuthorizationStatusSharingAuthorized,
                ),
                hasWrite = true,
            ),
        )
    }

    @Test
    fun answered_request_with_no_write_authorized_is_permanently_denied() {
        assertEquals(
            PermissionStatus.PermanentlyDenied,
            healthStatusOf(
                requestStatus = HKAuthorizationRequestStatusUnnecessary,
                writeStatuses = listOf(
                    HKAuthorizationStatusSharingDenied,
                    HKAuthorizationStatusNotDetermined,
                ),
                hasWrite = true,
            ),
        )
    }

    @Test
    fun answered_request_with_some_writes_authorized_is_limited() {
        assertEquals(
            PermissionStatus.Limited(LimitedReason.PartialHealthData),
            healthStatusOf(
                requestStatus = HKAuthorizationRequestStatusUnnecessary,
                writeStatuses = listOf(
                    HKAuthorizationStatusSharingAuthorized,
                    HKAuthorizationStatusSharingDenied,
                ),
                hasWrite = true,
            ),
        )
    }

    @Test
    fun blood_pressure_maps_to_systolic_and_diastolic() {
        val identifiers = HealthDataType.BloodPressure.iosObjectTypes().map { it.identifier }

        assertEquals(2, identifiers.size)
        assertEquals(
            setOfNotNull(
                HKQuantityTypeIdentifierBloodPressureSystolic,
                HKQuantityTypeIdentifierBloodPressureDiastolic,
            ),
            identifiers.toSet(),
        )
    }

    @Test
    fun a_type_without_a_healthkit_counterpart_maps_to_nothing() {
        assertTrue(HealthDataType.ActivityIntensity.iosObjectTypes().isEmpty())
    }
}
