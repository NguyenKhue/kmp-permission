package dev.lowtide.permission.location

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted

/** The CoreLocation mapping, without a location manager: full and reduced accuracy on each grant. */
class LocationPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        locationStatusOf(kCLAuthorizationStatusNotDetermined, reducedAccuracy = false),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        locationStatusOf(kCLAuthorizationStatusRestricted, reducedAccuracy = false),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        locationStatusOf(kCLAuthorizationStatusDenied, reducedAccuracy = false),
    )

    @Test
    fun when_in_use_with_full_accuracy_is_granted() = assertEquals(
        PermissionStatus.Granted,
        locationStatusOf(kCLAuthorizationStatusAuthorizedWhenInUse, reducedAccuracy = false),
    )

    @Test
    fun always_with_full_accuracy_is_granted() = assertEquals(
        PermissionStatus.Granted,
        locationStatusOf(kCLAuthorizationStatusAuthorizedAlways, reducedAccuracy = false),
    )

    @Test
    fun when_in_use_with_reduced_accuracy_is_limited() = assertEquals(
        PermissionStatus.Limited(LimitedReason.ApproximateLocation),
        locationStatusOf(kCLAuthorizationStatusAuthorizedWhenInUse, reducedAccuracy = true),
    )

    @Test
    fun always_with_reduced_accuracy_is_limited() = assertEquals(
        PermissionStatus.Limited(LimitedReason.ApproximateLocation),
        locationStatusOf(kCLAuthorizationStatusAuthorizedAlways, reducedAccuracy = true),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        locationStatusOf(99, reducedAccuracy = false),
    )
}
