import Foundation
#if canImport(TrustInsights)
import TrustInsights

/// The TrustInsights bridge: the only Objective-C surface the Kotlin handler sees.
///
/// Raw codes shared with `TrustInsightsPermissionHandler.ios.kt`:
///
/// | code  | meaning                                                    |
/// |-------|------------------------------------------------------------|
/// | `-1`  | unavailable: iOS < 27, `unavailable`, or the call threw     |
/// | `0`   | `notDetermined`                                            |
/// | `1`   | `denied`                                                   |
/// | `2`   | `authorized`                                               |
/// | `3`   | `deniedRequestable` (denied, but the system can still ask) |
/// | `4`   | a status this SDK does not know                            |
///
/// The context category is passed as an `Int` (`0` payment, `1` account, `2` resource use,
/// `3` communication, `4` other) because `OperationCategory` has no public raw value. The
/// requested evaluations are fixed to `IsLikelyBeingCoachedInsight.request(schema: .version1)`,
/// the only insight the SDK can express with public types. Only Objective-C types cross the
/// boundary — `Int` and a `(Int) -> Void` callback — because Kotlin 2.5's SwiftPM import reads the
/// generated Objective-C header.
@objc(KPTrustInsightsBridge)
public final class KPTrustInsightsBridge: NSObject {

    /// The current authorization for the context with `category`, reported through `completion`.
    @objc(statusWithCategory:completion:)
    public static func status(category: Int, completion: @escaping @Sendable (Int) -> Void) {
        Task {
            // The availability guard lives inside the escaping closure: an outer guard would not
            // reach the framework symbols used here.
            guard #available(iOS 27.0, *) else {
                completion(-1)
                return
            }
            do {
                let result = try await InsightEvaluator()
                    .authorizationStatus(for: context(for: category))
                completion(raw(for: result))
            } catch {
                completion(-1)
            }
        }
    }

    /// Shows TrustInsights' prompt for the context with `category` and reports what it left behind.
    @objc(requestWithCategory:completion:)
    public static func request(category: Int, completion: @escaping @Sendable (Int) -> Void) {
        Task {
            guard #available(iOS 27.0, *) else {
                completion(-1)
                return
            }
            do {
                let result = try await InsightEvaluator()
                    .requestAuthorization(for: context(for: category))
                completion(raw(for: result))
            } catch {
                completion(-1)
            }
        }
    }

    /// The context an app asks about: its operation category plus the one public insight.
    @available(iOS 27.0, *)
    private static func context(
        for category: Int
    ) -> InsightEvaluator.InsightContext<InsightEvaluator.InsightRequest<IsLikelyBeingCoachedInsight>> {
        InsightEvaluator.InsightContext(
            operationCategory: operationCategory(for: category),
            requestedEvaluations: IsLikelyBeingCoachedInsight.request(schema: .version1)
        )
    }

    @available(iOS 27.0, *)
    private static func operationCategory(for code: Int) -> InsightEvaluator.OperationCategory {
        switch code {
        case 0: return .payment
        case 1: return .account
        case 2: return .resourceUse
        case 3: return .communication
        default: return .other
        }
    }

    @available(iOS 27.0, *)
    private static func raw(for status: InsightEvaluator.AuthorizationStatus) -> Int {
        switch status {
        case .authorized: return 2
        case .notDetermined: return 0
        case .deniedRequestable: return 3
        case .denied: return 1
        case .unavailable: return -1
        @unknown default: return 4
        }
    }
}

#else

/// Fallback for an SDK without TrustInsights: the same surface, always unavailable.
@objc(KPTrustInsightsBridge)
public final class KPTrustInsightsBridge: NSObject {

    @objc(statusWithCategory:completion:)
    public static func status(category: Int, completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }

    @objc(requestWithCategory:completion:)
    public static func request(category: Int, completion: @escaping @Sendable (Int) -> Void) {
        completion(-1)
    }
}

#endif
