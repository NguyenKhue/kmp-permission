package dev.lowtide.permission.sensorkit

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The SensorKit permission, as the app asks for it: the sensors whose data it reads.
 *
 * A class rather than an object because SensorKit grants per sensor: the user turns each research
 * data stream on or off in Settings, so the permission is the set the app uses. Values compare by
 * the set, and an instance with no sensor is a programming error (the constructor throws): there
 * would be nothing to ask for. Keep the instance in a `val` and reuse it; the handler is built
 * once per instance.
 *
 * iOS 14+: `SRSensorReader(sensor).authorizationStatus`, asked with
 * `requestAuthorizationForSensors` for the whole set. Each sensor also arrived in a particular iOS
 * release, which the handler checks before naming its constant. All requested sensors authorized
 * reads [dev.lowtide.permission.PermissionStatus.Granted]; an unanswered sensor reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a refusal reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], because Settings is the only place
 * that can change it. A partial grant — some authorized, some refused — also reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] rather than inventing a
 * [dev.lowtide.permission.PermissionStatus.Limited] reason that does not describe SensorKit. A
 * sensor the running iOS does not have is dropped from the set; if that leaves nothing the status
 * is [dev.lowtide.permission.PermissionStatus.Unavailable]. No `Info.plist` key is involved: the
 * app must be granted the SensorKit entitlement
 * `com.apple.developer.sensorkit.reader.allow`, whose purpose dictionary names the sensors the
 * app reads, and SensorKit only works for research apps approved by Apple.
 *
 * Android: the platform has no SensorKit, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public class SensorKitPermission(
    public val sensors: Set<SensorKitSensor>,
) : Permission {

    init {
        require(sensors.isNotEmpty()) {
            "SensorKitPermission needs at least one sensor: SensorKit grants per sensor, so an " +
                "empty set has nothing to ask for."
        }
    }

    @PermissionModuleApi
    override val handler: PermissionHandler = sensorKitHandler(sensors)

    override fun equals(other: Any?): Boolean =
        other is SensorKitPermission && other.sensors == sensors

    override fun hashCode(): Int = sensors.hashCode()

    override fun toString(): String = "SensorKitPermission(sensors=$sensors)"
}

/**
 * A SensorKit data stream, named after its `SRSensor` constant.
 *
 * The streams arrived across several iOS releases. The handler drops an entry the running iOS does
 * not know, because naming its constant on that OS would ask SensorKit for data it cannot collect;
 * if every requested stream is dropped, the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable].
 */
public enum class SensorKitSensor {
    /** Environmental brightness and colour. */
    AmbientLightSensor,

    /** Device acceleration. */
    Accelerometer,

    /** Device rotation rate. */
    RotationRate,

    /** Frequently visited locations. */
    Visits,

    /** Step count. */
    PedometerData,

    /** App, notification and website usage. */
    DeviceUsageReport,

    /** Messages usage, without the contacts' identity. */
    MessagesUsageReport,

    /** Phone usage, without the contacts' identity. */
    PhoneUsageReport,

    /** Apple Watch on-wrist state. */
    OnWristState,

    /** Keyboard typing metrics. */
    KeyboardMetrics,

    /** Voice metrics from Siri sessions. */
    SiriSpeechMetrics,

    /** Voice metrics from phone calls. */
    TelephonySpeechMetrics,

    /** Ambient pressure and temperature. */
    AmbientPressure,

    /** Interaction with photo and video content in messaging apps. */
    MediaEvents,

    /** Apple Watch on-wrist temperature while sleeping. */
    WristTemperature,

    /** Estimated heart rate. */
    HeartRate,

    /** Face metrics. */
    FaceMetrics,

    /** Distance and speed. */
    Odometer,

    /** Electrocardiogram samples. */
    Electrocardiogram,

    /** Photoplethysmogram samples. */
    Photoplethysmogram,

    /** Acoustic settings. */
    AcousticSettings,

    /** Sleep sessions. */
    SleepSessions,

    /** Headphone motion. */
    HeadphoneMotion,

    /** Headphone settings. */
    HeadphoneSettings,
}

/**
 * The platform implementation of [SensorKitPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the class itself stays a plain `commonMain` class.
 */
internal expect fun sensorKitHandler(sensors: Set<SensorKitSensor>): PermissionHandler
