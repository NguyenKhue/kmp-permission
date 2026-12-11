// swift-tools-version: 6.0

// The Swift side of the modules whose frameworks exist only in Swift.
//
// Kotlin cannot import a pure Swift framework (AlarmKit, WorkoutKit, …) directly, so each module
// ships a small @objc bridge class under `permission-<name>/swift`. Kotlin 2.5's SwiftPM import
// reads the Objective-C header Swift generates for these targets; the Gradle modules point at this
// package with `localSwiftPackage(directory = <repo root>)` while developing, and at the published
// git URL + tag when the library is consumed (`kmpPermission.swiftPackageUrl`).
//
// Keep the deployment target at iOS 15 and guard every framework with `#available` in the Swift
// sources: a package that raised the floor would raise the floor of every app using any one module.
//
// permission-wifi-sharing has no target here: WiFiInfrastructure authorizes one ASAccessory from
// AccessorySetupKit at a time and has no status getter, so a status-shaped bridge cannot exist.
// See WifiNetworkSharingPermission.
//
// Swift 5 language mode rather than 6: the bridges hop into `Task` to call framework async APIs and
// hand the answer back through an Objective-C completion, and strict concurrency adds nothing to
// code that never shares state across threads.

import PackageDescription

let package = Package(
    name: "KmpPermission",
    platforms: [
        .iOS(.v15),
    ],
    products: [
        .library(name: "KmpPermissionAlarmBridge", targets: ["KmpPermissionAlarmBridge"]),
        .library(name: "KmpPermissionWorkoutBridge", targets: ["KmpPermissionWorkoutBridge"]),
        .library(name: "KmpPermissionFinanceBridge", targets: ["KmpPermissionFinanceBridge"]),
        .library(name: "KmpPermissionScreenTimeBridge", targets: ["KmpPermissionScreenTimeBridge"]),
        .library(
            name: "KmpPermissionCriticalMessagingBridge",
            targets: ["KmpPermissionCriticalMessagingBridge"]
        ),
        .library(
            name: "KmpPermissionTrustInsightsBridge",
            targets: ["KmpPermissionTrustInsightsBridge"]
        ),
    ],
    targets: [
        .target(name: "KmpPermissionAlarmBridge", path: "permission-alarm/swift"),
        .target(name: "KmpPermissionWorkoutBridge", path: "permission-workout/swift"),
        .target(name: "KmpPermissionFinanceBridge", path: "permission-finance/swift"),
        .target(name: "KmpPermissionScreenTimeBridge", path: "permission-screen-time/swift"),
        .target(
            name: "KmpPermissionCriticalMessagingBridge",
            path: "permission-critical-messaging/swift"
        ),
        .target(
            name: "KmpPermissionTrustInsightsBridge",
            path: "permission-trust-insights/swift"
        ),
    ],
    swiftLanguageModes: [.v5]
)
