import Foundation
import SensorKit

/// The names of the sensors that came with iOS 27; null on an older one.
@objc(KPSensorKitBridge)
public final class KPSensorKitBridge: NSObject {

    @objc(headphoneMotion)
    public static func headphoneMotion() -> String? {
        guard #available(iOS 27.0, *) else { return nil }
        return SRSensor.headphoneMotion.rawValue
    }

    @objc(headphoneSettings)
    public static func headphoneSettings() -> String? {
        guard #available(iOS 27.0, *) else { return nil }
        return SRSensor.headphoneSettings.rawValue
    }
}
