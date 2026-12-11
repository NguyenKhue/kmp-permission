package dev.lowtide.permission.finance

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The financial-data permission, as the app asks for it: permission to read the user's bank
 * accounts and transactions through FinanceKit.
 *
 * iOS 17.4 and later: `FinanceStore.shared.authorizationStatus()`, asked with
 * `FinanceStore.shared.requestAuthorization()`; both are `async throws`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined], and a case from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 17.4 the
 * status is [dev.lowtide.permission.PermissionStatus.Unavailable]. A call that throws — no
 * entitlement, no signed-in iCloud account, a store that cannot answer — also reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable], because no honest status can be read and a
 * false grant would be worse.
 *
 * The app declares `NSFinancialDataUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw. It must also enable the FinanceKit capability in Xcode,
 * which adds the entitlement `com.apple.developer.financekit` to its signature: without it every
 * call to `FinanceStore` throws, which is why the module reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable] rather than pretending the user refused.
 *
 * Android: [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and
 * the app declares no permission for it. Android has no FinanceKit; financial data comes from each
 * bank's own app or an aggregator SDK, with no platform permission.
 *
 * An app that uses this module must run
 * `XCODEPROJ_PATH=… ./gradlew :permission-finance:integrateLinkagePackage` once and commit the
 * Xcode project changes: the iOS handler calls FinanceKit through a Swift package, and SwiftPM
 * import is an Alpha feature in Kotlin 2.5.
 *
 * **The entitlement is not optional.** Without `com.apple.developer.financekit` (granted by Apple on
 * request) FinanceKit stops the process with `fatalError("Process is not entitled")` on the first
 * status or request call — measured on the iOS 27.2 simulator. It is a trap, not a thrown error, and
 * iOS has no public API to read an app's own entitlements, so this module cannot catch or prevent it:
 * only add this permission to an app that has the entitlement.
 */
public object FinanceKitPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = financeHandler()
}

/**
 * The platform implementation of [FinanceKitPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun financeHandler(): PermissionHandler
