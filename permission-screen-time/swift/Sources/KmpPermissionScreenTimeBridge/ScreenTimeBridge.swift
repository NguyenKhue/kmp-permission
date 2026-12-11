import Foundation
#if canImport(FamilyControls)
import FamilyControls

/// The FamilyControls bridge: the only Objective-C surface the Kotlin handler sees.
///
/// Raw codes shared with `ScreenTimePermissionHandler.ios.kt`:
///
/// | code  | meaning                                             |
/// |-------|-----------------------------------------------------|
/// | `-1`  | unavailable: iOS < 15, or the request needs iOS 16  |
/// | `0`   | `notDetermined`                                     |
/// | `1`   | `denied`                                            |
/// | `2`   | `approved`                                          |
/// | `3`   | `approvedWithDataAccess` (iOS 26.4)                 |
/// | `4`   | a status this SDK does not know                     |
///
/// Only Objective-C types cross the boundary — `Int` and a `(Int) -> Void` callback — because
/// Kotlin 2.5's SwiftPM import reads the generated Objective-C header, not Swift types.
@objc(KPScreenTimeBridge)
public final class KPScreenTimeBridge: NSObject {

    /// The current FamilyControls authorization status, or `-1` when FamilyControls is missing.
    @objc public static func status() -> Int {
        guard #available(iOS 15.0, *) else { return -1 }
        let state = AuthorizationCenter.shared.authorizationStatus
        switch state {
        case .notDetermined: return 0
        case .denied: return 1
        case .approved: return 2
        @unknown default:
            if #available(iOS 26.4, *), case .approvedWithDataAccess = state {
                return 3
            }
            return 4
        }
    }

    /// Shows FamilyControls' prompt for `member` (`0` child, `1` individual) and reports the
    /// status it left behind.
    ///
    /// `requestAuthorization(for:)` is iOS 16; on iOS 15 the request reports `-1` without showing
    /// anything. A thrown error is ignored and the status re-read, because the user may have
    /// answered before the error surfaced.
    @objc(requestForMember:completion:)
    public static func request(member: Int, completion: @escaping @Sendable (Int) -> Void) {
        Task {
            // The availability guard lives inside the escaping closure: an outer guard would not
            // reach the framework symbols used here.
            guard #available(iOS 16.0, *) else {
                completion(-1)
                return
            }
            let target: FamilyControlsMember = member == 0 ? .child : .individual
            do {
                try await AuthorizationCenter.shared.requestAuthorization(for: target)
            } catch {
                // The prompt may already have recorded the answer; report what the system says.
            }
            completion(status())
        }
    }
}

#else

/// Fallback for an SDK without FamilyControls: the same surface, always unavailable.
@objc(KPScreenTimeBridge)
public final class KPScreenTimeBridge: NSObject {

    @objc public static func status() -> Int {
        -1
    }

    @objc(requestForMember:completion:)
    public static func request(member: Int, completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }
}

#endif
