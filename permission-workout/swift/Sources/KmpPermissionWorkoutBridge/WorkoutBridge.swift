import Foundation
#if canImport(WorkoutKit)
import WorkoutKit

/// The WorkoutKit bridge: the only Objective-C surface the Kotlin handler sees.
///
/// Raw codes shared with `WorkoutSchedulerPermissionHandler.ios.kt`. They are the framework's own
/// `AuthorizationState` raw values (`Int`), which is stable across releases:
///
/// | code  | meaning                                                        |
/// |-------|----------------------------------------------------------------|
/// | `-1`  | unavailable: iOS < 17, or `WorkoutScheduler.isSupported` false |
/// | `0`   | `notDetermined`                                                |
/// | `1`   | `restricted`                                                   |
/// | `2`   | `denied`                                                       |
/// | `3`   | `authorized`                                                   |
/// | other | a state this SDK does not know                                 |
///
/// `authorizationState` and `requestAuthorization()` are `async`, so both methods report through a
/// completion; Kotlin suspends on it. Only Objective-C types cross the boundary — `Int` and a
/// `(Int) -> Void` callback — because Kotlin 2.5's SwiftPM import reads the generated Objective-C
/// header, not Swift types.
@objc(KPWorkoutBridge)
public final class KPWorkoutBridge: NSObject {

    /// The current workout-scheduling state, reported through `completion`.
    @objc(statusWithCompletion:)
    public static func status(completion: @escaping @Sendable (Int) -> Void) {
        Task {
            // The availability guard lives inside the escaping closure: an outer guard would not
            // reach the framework symbols used here.
            guard #available(iOS 17.0, *) else {
                completion(-1)
                return
            }
            guard WorkoutScheduler.isSupported else {
                completion(-1)
                return
            }
            let state = await WorkoutScheduler.shared.authorizationState
            completion(raw(for: state))
        }
    }

    /// Shows WorkoutKit's prompt and reports the state it left behind.
    @objc(requestWithCompletion:)
    public static func request(completion: @escaping @Sendable (Int) -> Void) {
        Task {
            guard #available(iOS 17.0, *) else {
                completion(-1)
                return
            }
            guard WorkoutScheduler.isSupported else {
                completion(-1)
                return
            }
            let state = await WorkoutScheduler.shared.requestAuthorization()
            completion(raw(for: state))
        }
    }

    /// WorkoutKit's raw values, with an unknown case folded into its own code.
    @available(iOS 17.0, *)
    private static func raw(for state: WorkoutScheduler.AuthorizationState) -> Int {
        switch state {
        case .notDetermined: return 0
        case .restricted: return 1
        case .denied: return 2
        case .authorized: return 3
        @unknown default: return 4
        }
    }
}

#else

/// Fallback for an SDK without WorkoutKit: the same surface, always unavailable.
@objc(KPWorkoutBridge)
public final class KPWorkoutBridge: NSObject {

    @objc(statusWithCompletion:)
    public static func status(completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }

    @objc(requestWithCompletion:)
    public static func request(completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }
}

#endif
