import Foundation
#if canImport(FinanceKit)
import FinanceKit

/// The FinanceKit bridge: the only Objective-C surface the Kotlin handler sees.
///
/// Raw codes shared with `FinancePermissionHandler.ios.kt`:
///
/// | code  | meaning                                          |
/// |-------|--------------------------------------------------|
/// | `-1`  | unavailable: iOS < 17.4, no FinanceKit data on this device, or `FinanceStore` threw |
/// | `0`   | `notDetermined`                                  |
/// | `1`   | `denied`                                         |
/// | `2`   | `authorized`                                     |
/// | other | a status this SDK does not know                  |
///
/// `authorizationStatus()` and `requestAuthorization()` are `async throws`, so both methods report
/// through a completion; Kotlin suspends on it. A thrown error is `-1`: the app may be missing the
/// `com.apple.developer.financekit` entitlement or an iCloud account, and guessing a user refusal
/// would be wrong. Only Objective-C types cross the boundary — `Int` and a `(Int) -> Void`
/// callback — because Kotlin 2.5's SwiftPM import reads the generated Objective-C header.
@objc(KPFinanceBridge)
public final class KPFinanceBridge: NSObject {

    /// The current FinanceKit status, reported through `completion`.
    @objc(statusWithCompletion:)
    public static func status(completion: @escaping @Sendable (Int) -> Void) {
        Task {
            // The availability guard lives inside the escaping closure: an outer guard would not
            // reach the framework symbols used here.
            guard #available(iOS 17.4, *) else {
                completion(-1)
                return
            }
            // Apple's rule: check availability first. On a device without FinanceKit data (the
            // simulator, an iPad, a region without Apple Card or Wallet orders) the store traps
            // instead of throwing.
            guard FinanceStore.isDataAvailable(.financialData) else {
                completion(-1)
                return
            }
            do {
                let status = try await FinanceStore.shared.authorizationStatus()
                completion(raw(for: status))
            } catch {
                completion(-1)
            }
        }
    }

    /// Shows FinanceKit's prompt and reports the status it left behind.
    @objc(requestWithCompletion:)
    public static func request(completion: @escaping @Sendable (Int) -> Void) {
        Task {
            guard #available(iOS 17.4, *) else {
                completion(-1)
                return
            }
            // Apple's rule: check availability first. On a device without FinanceKit data (the
            // simulator, an iPad, a region without Apple Card or Wallet orders) the store traps
            // instead of throwing.
            guard FinanceStore.isDataAvailable(.financialData) else {
                completion(-1)
                return
            }
            do {
                let status = try await FinanceStore.shared.requestAuthorization()
                completion(raw(for: status))
            } catch {
                completion(-1)
            }
        }
    }

    @available(iOS 17.4, *)
    private static func raw(for status: FinanceKit.AuthorizationStatus) -> Int {
        switch status {
        case .notDetermined: return 0
        case .denied: return 1
        case .authorized: return 2
        @unknown default: return 3
        }
    }
}

#else

/// Fallback for an SDK without FinanceKit: the same surface, always unavailable.
@objc(KPFinanceBridge)
public final class KPFinanceBridge: NSObject {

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
