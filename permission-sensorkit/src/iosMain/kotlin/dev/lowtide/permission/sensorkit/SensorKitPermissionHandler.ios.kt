@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.sensorkit

import kotlinx.cinterop.CValue
import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.SensorKit.SRAuthorizationStatusAuthorized
import platform.SensorKit.SRAuthorizationStatusDenied
import platform.SensorKit.SRAuthorizationStatusNotDetermined
import platform.SensorKit.SRSensorAccelerometer
import platform.SensorKit.SRSensorAcousticSettings
import platform.SensorKit.SRSensorAmbientLightSensor
import platform.SensorKit.SRSensorAmbientPressure
import platform.SensorKit.SRSensorDeviceUsageReport
import platform.SensorKit.SRSensorElectrocardiogram
import platform.SensorKit.SRSensorFaceMetrics
import platform.SensorKit.SRSensorHeadphoneMotion
import platform.SensorKit.SRSensorHeadphoneSettings
import platform.SensorKit.SRSensorHeartRate
import platform.SensorKit.SRSensorKeyboardMetrics
import platform.SensorKit.SRSensorMediaEvents
import platform.SensorKit.SRSensorMessagesUsageReport
import platform.SensorKit.SRSensorOdometer
import platform.SensorKit.SRSensorOnWristState
import platform.SensorKit.SRSensorPedometerData
import platform.SensorKit.SRSensorPhoneUsageReport
import platform.SensorKit.SRSensorPhotoplethysmogram
import platform.SensorKit.SRSensorReader
import platform.SensorKit.SRSensorRotationRate
import platform.SensorKit.SRSensorSiriSpeechMetrics
import platform.SensorKit.SRSensorSleepSessions
import platform.SensorKit.SRSensorTelephonySpeechMetrics
import platform.SensorKit.SRSensorVisits
import platform.SensorKit.SRSensorWristTemperature
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * Maps the per-sensor answers to the library's seven statuses.
 *
 * Every requested sensor being authorized is the grant. An unanswered sensor means the prompt is
 * still pending, so the set reads [PermissionStatus.NotDetermined]. A refused sensor reads
 * [PermissionStatus.PermanentlyDenied]: SensorKit only offers the prompt once and Settings is the
 * only place the user can turn the stream back on.
 *
 * A partial grant — some authorized, some denied — also reads
 * [PermissionStatus.PermanentlyDenied]. `Limited` would be the closer state, but its reasons
 * describe location, photos, contacts, calendar, notifications and health; none is true of a
 * SensorKit stream, and a fabricated reason would mislead the UI. The fold is honest about the
 * upgrade path: Settings, not another prompt.
 *
 * SensorKit has no enum for its authorization status — the constants are integers — so a value
 * this version does not know can arrive at runtime. It is logged and reads
 * [PermissionStatus.PermanentlyDenied], never a false grant. An empty list has nothing to read and
 * reads [PermissionStatus.Unavailable].
 */
internal fun sensorKitStatusOf(statuses: List<Long>): PermissionStatus = when {
    statuses.isEmpty() -> PermissionStatus.Unavailable
    statuses.any { it == SRAuthorizationStatusDenied } -> PermissionStatus.PermanentlyDenied
    statuses.any { it == SRAuthorizationStatusNotDetermined } -> PermissionStatus.NotDetermined
    statuses.all { it == SRAuthorizationStatusAuthorized } -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown SRAuthorizationStatus $statuses, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * SensorKit on iOS 14+: one `SRSensorReader` per requested sensor.
 *
 * The readers are created per call rather than kept: a reader holds no state this module needs,
 * and SensorKit's own store keeps the authorization. A sensor whose constant the running iOS does
 * not have is dropped before a reader names it, because touching that constant on an older OS is
 * exactly what the availability annotation forbids; if every sensor is dropped the status is
 * [PermissionStatus.Unavailable] and [prompt] does nothing.
 *
 * The entitlement `com.apple.developer.sensorkit.reader.allow` and Apple's approval are the app's
 * job; without them the request fails without a prompt, which the controller reads as
 * [PermissionStatus.PermanentlyDenied] through [status].
 *
 * `requestAuthorizationForSensors` reports through a completion handler, which may arrive on any
 * queue; [prompt] hops to the main queue and resumes once.
 */
internal class SensorKitIosHandler(
    private val sensors: Set<SensorKitSensor>,
) : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus {
        if (!isSupported()) return PermissionStatus.Unavailable
        val supported = supportedSensors()
        if (supported.isEmpty()) return PermissionStatus.Unavailable
        return sensorKitStatusOf(supported.map { SRSensorReader(sensorKitName(it)).authorizationStatus })
    }

    override suspend fun prompt() {
        if (!isSupported()) return
        val supported = supportedSensors()
        if (supported.isEmpty()) return

        suspendCancellableCoroutine<Unit> { continuation ->
            SRSensorReader.requestAuthorizationForSensors(
                supported.mapTo(mutableSetOf()) { sensorKitName(it) },
            ) { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }

    /** The requested sensors this OS knows, in the declaration order of the enum. */
    private fun supportedSensors(): List<SensorKitSensor> =
        SensorKitSensor.entries.filter { sensor ->
            sensor in sensors &&
                NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
                    minimumIosVersionOf(sensor),
                )
        }
}

/**
 * The `SRSensor` constant behind a [SensorKitSensor].
 *
 * A `when` rather than a stored raw string, so the Kotlin name cannot drift from the SDK's
 * constant: the compiler checks every entry, and a new enum case is a compile error until it is
 * mapped.
 */
private fun sensorKitName(sensor: SensorKitSensor): String? = when (sensor) {
    SensorKitSensor.AmbientLightSensor -> SRSensorAmbientLightSensor
    SensorKitSensor.Accelerometer -> SRSensorAccelerometer
    SensorKitSensor.RotationRate -> SRSensorRotationRate
    SensorKitSensor.Visits -> SRSensorVisits
    SensorKitSensor.PedometerData -> SRSensorPedometerData
    SensorKitSensor.DeviceUsageReport -> SRSensorDeviceUsageReport
    SensorKitSensor.MessagesUsageReport -> SRSensorMessagesUsageReport
    SensorKitSensor.PhoneUsageReport -> SRSensorPhoneUsageReport
    SensorKitSensor.OnWristState -> SRSensorOnWristState
    SensorKitSensor.KeyboardMetrics -> SRSensorKeyboardMetrics
    SensorKitSensor.SiriSpeechMetrics -> SRSensorSiriSpeechMetrics
    SensorKitSensor.TelephonySpeechMetrics -> SRSensorTelephonySpeechMetrics
    SensorKitSensor.AmbientPressure -> SRSensorAmbientPressure
    SensorKitSensor.MediaEvents -> SRSensorMediaEvents
    SensorKitSensor.WristTemperature -> SRSensorWristTemperature
    SensorKitSensor.HeartRate -> SRSensorHeartRate
    SensorKitSensor.FaceMetrics -> SRSensorFaceMetrics
    SensorKitSensor.Odometer -> SRSensorOdometer
    SensorKitSensor.Electrocardiogram -> SRSensorElectrocardiogram
    SensorKitSensor.Photoplethysmogram -> SRSensorPhotoplethysmogram
    SensorKitSensor.AcousticSettings -> SRSensorAcousticSettings
    SensorKitSensor.SleepSessions -> SRSensorSleepSessions
    SensorKitSensor.HeadphoneMotion -> SRSensorHeadphoneMotion
    SensorKitSensor.HeadphoneSettings -> SRSensorHeadphoneSettings
}

/**
 * The first iOS version whose SDK declares [sensor]'s `SRSensor` constant.
 *
 * The values come from the availability annotation on each constant in `SRSensors.h`: most date
 * from SensorKit's introduction, while the speech, pressure, media, wrist, heart, face, odometer,
 * ECG, acoustic, sleep and headphone streams arrived in later releases. Naming a constant the
 * running OS does not have would be a link-time hazard, so the handler drops the sensor first.
 */
private fun minimumIosVersionOf(sensor: SensorKitSensor): CValue<NSOperatingSystemVersion> =
    when (sensor) {
        SensorKitSensor.AmbientLightSensor,
        SensorKitSensor.Accelerometer,
        SensorKitSensor.RotationRate,
        SensorKitSensor.Visits,
        SensorKitSensor.PedometerData,
        SensorKitSensor.DeviceUsageReport,
        SensorKitSensor.MessagesUsageReport,
        SensorKitSensor.PhoneUsageReport,
        SensorKitSensor.OnWristState,
        SensorKitSensor.KeyboardMetrics -> version(14, 0)

        SensorKitSensor.SiriSpeechMetrics,
        SensorKitSensor.TelephonySpeechMetrics -> version(15, 0)

        SensorKitSensor.AmbientPressure -> version(15, 4)

        SensorKitSensor.MediaEvents -> version(16, 4)

        SensorKitSensor.WristTemperature,
        SensorKitSensor.HeartRate,
        SensorKitSensor.FaceMetrics,
        SensorKitSensor.Odometer -> version(17, 0)

        SensorKitSensor.Electrocardiogram,
        SensorKitSensor.Photoplethysmogram -> version(17, 4)

        SensorKitSensor.AcousticSettings,
        SensorKitSensor.SleepSessions -> version(26, 0)

        SensorKitSensor.HeadphoneMotion,
        SensorKitSensor.HeadphoneSettings -> version(27, 0)
    }

/** One availability version; SensorKit never needs a nonzero patch level. */
private fun version(major: Long, minor: Long): CValue<NSOperatingSystemVersion> =
    cValue { majorVersion = major; minorVersion = minor; patchVersion = 0 }

/** Whether this process runs an OS that has SensorKit at all (iOS 14 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(version(14, 0))

internal actual fun sensorKitHandler(sensors: Set<SensorKitSensor>): PermissionHandler =
    SensorKitIosHandler(sensors)
