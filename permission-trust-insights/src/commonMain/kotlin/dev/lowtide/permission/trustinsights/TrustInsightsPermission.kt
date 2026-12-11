package dev.lowtide.permission.trustinsights

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The operation category an app evaluates insights for.
 *
 * `InsightContext.operationCategory` is part of the context the system authorizes, so the app
 * declares what it is doing; [Other] is the fallback for anything that does not fit.
 */
public enum class TrustInsightsOperationCategory {
    Payment,
    Account,
    ResourceUse,
    Communication,
    Other,
}

/**
 * The Trust Insights permission, as the app asks for it: authorization to evaluate an insight
 * context through TrustInsights.
 *
 * A class rather than an object because `InsightEvaluator.authorizationStatus(for:)` authorizes a
 * context, and the operation category is the part of that context the app chooses.
 * `InsightContext` also carries the requested evaluations, and the SDK exposes one public insight
 * type, so this module fixes that part to
 * `IsLikelyBeingCoachedInsight.request(schema: .version1)`. An app that evaluates another context
 * is asking a different question: its own `InsightEvaluator` call decides the authorization, and
 * this permission's status may not match. If Apple publishes more insight types, they get their
 * own modules rather than an untyped parameter here. Values compare by
 * [operationCategory], and the handler is built once per instance, so keep the instance in a `val`
 * and reuse it.
 *
 * iOS 27 and later: `InsightEvaluator.authorizationStatus(for:)`, asked with
 * `InsightEvaluator.requestAuthorization(for:)`; both are `async throws`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined], `deniedRequestable` — denied, but the
 * system can still ask — reads [dev.lowtide.permission.PermissionStatus.NotDetermined] because a
 * prompt can still change it, and `unavailable` reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. Below iOS 27 the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]; a call that throws (no entitlement, no
 * server answer) also reads [dev.lowtide.permission.PermissionStatus.Unavailable], because no
 * honest status can be read.
 *
 * There is no `Info.plist` usage key. The app must enable the Trust Insights capability in Xcode,
 * which adds the entitlement `com.apple.developer.trustinsights.base`; `InsightError` reports a
 * missing entitlement as unavailable rather than as a user refusal.
 *
 * Android: [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing,
 * and the app declares no permission for it. Android has no TrustInsights counterpart.
 *
 * An app that uses this module must run
 * `XCODEPROJ_PATH=… ./gradlew :permission-trust-insights:integrateLinkagePackage` once and commit
 * the Xcode project changes: the iOS handler calls TrustInsights through a Swift package, and
 * SwiftPM import is an Alpha feature in Kotlin 2.5.
 */
public class TrustInsightsPermission(
    public val operationCategory: TrustInsightsOperationCategory =
        TrustInsightsOperationCategory.Other,
) : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = trustInsightsHandler(operationCategory)

    override fun equals(other: Any?): Boolean =
        other is TrustInsightsPermission && other.operationCategory == operationCategory

    override fun hashCode(): Int = operationCategory.hashCode()

    override fun toString(): String =
        "TrustInsightsPermission(operationCategory=$operationCategory)"
}

/**
 * The platform implementation of [TrustInsightsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the permission itself stays a plain `commonMain` class.
 */
internal expect fun trustInsightsHandler(
    operationCategory: TrustInsightsOperationCategory,
): PermissionHandler
