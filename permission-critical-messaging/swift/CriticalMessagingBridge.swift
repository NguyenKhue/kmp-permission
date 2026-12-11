import Foundation
#if canImport(Messages)
import Messages

/// The Messages bridge: the only Objective-C surface the Kotlin handler sees.
///
/// Raw codes shared with `CriticalMessagingPermissionHandler.ios.kt`. The framework answers per
/// recipient, so the bridge folds the per-recipient answers into one aggregate:
///
/// | code  | meaning                                                        |
/// |-------|----------------------------------------------------------------|
/// | `-1`  | unavailable: iOS < 18.2, no recipients, or the call threw       |
/// | `0`   | not determined: not every recipient is approved, none is denied |
/// | `1`   | denied: at least one recipient is denied                        |
/// | `2`   | granted: every recipient is approved                            |
/// | other | an answer this SDK does not know                                |
///
/// Only Objective-C types cross the boundary — an array of `String`s and a `(Int) -> Void`
/// callback — because Kotlin 2.5's SwiftPM import reads the generated Objective-C header.
@objc(KPCriticalMessagingBridge)
public final class KPCriticalMessagingBridge: NSObject {

    /// The aggregate authorization of `recipients`, reported through `completion`.
    @objc(statusForRecipients:completion:)
    public static func status(recipients: [String], completion: @escaping @Sendable (Int) -> Void) {
        Task {
            // The availability guard lives inside the escaping closure: an outer guard would not
            // reach the framework symbols used here.
            guard #available(iOS 18.2, *) else {
                completion(-1)
                return
            }
            guard !recipients.isEmpty else {
                completion(-1)
                return
            }
            do {
                let addresses = recipients.map { MSRecipient(phoneNumber: $0) }
                let statuses = try await MSCriticalSMSMessenger().checkAuthorizationStatus(for: addresses)
                completion(aggregate(statuses))
            } catch {
                completion(-1)
            }
        }
    }

    /// Shows the per-recipient authorization alerts and reports the aggregate they left behind.
    @objc(requestForRecipients:completion:)
    public static func request(recipients: [String], completion: @escaping @Sendable (Int) -> Void) {
        Task {
            guard #available(iOS 18.2, *) else {
                completion(-1)
                return
            }
            guard !recipients.isEmpty else {
                completion(-1)
                return
            }
            do {
                let addresses = recipients.map { MSRecipient(phoneNumber: $0) }
                let statuses = try await MSCriticalSMSMessenger().requestAuthorization(for: addresses)
                completion(aggregate(statuses))
            } catch {
                completion(-1)
            }
        }
    }

    /// Folds the per-recipient answers into the aggregate documented above.
    @available(iOS 18.2, *)
    private static func aggregate(
        _ statuses: [MSRecipient: MSCriticalMessagingAuthorizationStatus]
    ) -> Int {
        if statuses.isEmpty {
            return -1
        }
        if statuses.values.contains(where: { $0 == .denied }) {
            return 1
        }
        if statuses.values.allSatisfy({ $0 == .approved }) {
            return 2
        }
        return 0
    }
}

#else

/// Fallback for an SDK without Messages: the same surface, always unavailable.
@objc(KPCriticalMessagingBridge)
public final class KPCriticalMessagingBridge: NSObject {

    @objc(statusForRecipients:completion:)
    public static func status(recipients: [String], completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }

    @objc(requestForRecipients:completion:)
    public static func request(recipients: [String], completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }
}

#endif
