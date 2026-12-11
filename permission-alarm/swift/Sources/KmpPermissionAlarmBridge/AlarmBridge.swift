import Foundation
#if canImport(AlarmKit)
import AlarmKit

/// The AlarmKit bridge: the only Objective-C surface the Kotlin handler sees.
///
/// Raw codes shared with `AlarmPermissionHandler.ios.kt`:
///
/// | code  | meaning                                                   |
/// |-------|-----------------------------------------------------------|
/// | `-1`  | unavailable: AlarmKit is missing (iOS < 26) or not linked  |
/// | `0`   | `notDetermined`                                           |
/// | `1`   | `denied`                                                  |
/// | `2`   | `authorized`                                              |
/// | other | an authorization state this SDK does not know             |
///
/// Only Objective-C types cross the boundary — an `Int` and a `(Int) -> Void` callback — because
/// Kotlin 2.5's SwiftPM import reads the generated Objective-C header, not Swift types.
@objc(KPAlarmBridge)
public final class KPAlarmBridge: NSObject {

    /// The current AlarmKit authorization state, or `-1` when AlarmKit cannot be used.
    @objc public static func status() -> Int {
        guard #available(iOS 26.0, *) else { return -1 }
        switch AlarmManager.shared.authorizationState {
        case .notDetermined: return 0
        case .denied: return 1
        case .authorized: return 2
        @unknown default: return 3
        }
    }

    /// Shows AlarmKit's prompt and reports the state it left behind.
    ///
    /// `requestAuthorization()` throws when the request cannot be made; the state is re-read rather
    /// than built from the return value, so an error still reports what the system actually says.
    @objc public static func request(_ completion: @escaping @Sendable (Int) -> Void) {
        Task {
            guard #available(iOS 26.0, *) else {
                completion(-1)
                return
            }
            _ = try? await AlarmManager.shared.requestAuthorization()
            completion(status())
        }
    }
}

#else

/// Fallback for an SDK without AlarmKit (Xcode before 26): the same surface, always unavailable.
@objc(KPAlarmBridge)
public final class KPAlarmBridge: NSObject {

    @objc public static func status() -> Int {
        -1
    }

    @objc public static func request(_ completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }
}

#endif
