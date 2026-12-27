import CoreTelephony
import Foundation

/// The iOS 27 half of `CTCellularPlanStatus`: the only Objective-C surface the Kotlin handler sees.
///
/// `raw` is `CTCellularPlanStatus.Authorization` as Apple numbers it: `0` not authorized, `1`
/// authorized, `2` restricted, `3` not supported. `-1` means iOS < 27. An error comes along as it is.
@objc(KPCellularPlanBridge)
public final class KPCellularPlanBridge: NSObject {

    /// The current authorization for the line with `phoneNumber`.
    @objc(statusForPhoneNumber:completion:)
    public static func status(phoneNumber: String, completion: @escaping @Sendable (Int, NSError?) -> Void) {
        guard #available(iOS 27.0, *) else { return completion(-1, nil) }
        CTCellularPlanStatus.getAuthorizationStatus(forPhoneNumber: phoneNumber) { status, error in
            completion(status.rawValue, error as NSError?)
        }
    }

    /// Shows the system's prompt for the line with `phoneNumber` and reports what it left behind.
    @objc(requestForPhoneNumber:completion:)
    public static func request(phoneNumber: String, completion: @escaping @Sendable (Int, NSError?) -> Void) {
        guard #available(iOS 27.0, *) else { return completion(-1, nil) }
        CTCellularPlanStatus.requestAuthorization(forPhoneNumber: phoneNumber) { status, error in
            completion(status.rawValue, error as NSError?)
        }
    }
}
