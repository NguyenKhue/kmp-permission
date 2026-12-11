// swift-tools-version: 6.0

// The Swift half of permission-workout. WorkoutKit has no Objective-C API, so KPWorkoutBridge exposes
// what the Kotlin handler needs through @objc. Gradle (kmp-permission.swift-bridge) builds this
// target into a static library inside the module's klib; open this folder in Xcode to edit it.
//
// iOS 15 like the rest of the library; WorkoutKit is reached only behind #available and weak-linked.

import PackageDescription

let package = Package(
    name: "KmpPermissionWorkoutBridge",
    platforms: [.iOS(.v15)],
    products: [.library(name: "KmpPermissionWorkoutBridge", type: .static, targets: ["KmpPermissionWorkoutBridge"])],
    targets: [.target(name: "KmpPermissionWorkoutBridge")],
    swiftLanguageModes: [.v5]
)
