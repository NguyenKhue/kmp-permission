// swift-tools-version: 6.0

// The Swift half of permission-cellular-plan. The authorization calls came with iOS 27, and Kotlin
// has bindings for them only from 2.5 on, so KPCellularPlanBridge exposes them through @objc. Gradle
// (kmp-permission.swift-bridge) builds this target into a static library inside the module's klib.

import PackageDescription

let package = Package(
    name: "KmpPermissionCellularPlanBridge",
    platforms: [.iOS(.v15)],
    products: [.library(name: "KmpPermissionCellularPlanBridge", type: .static, targets: ["KmpPermissionCellularPlanBridge"])],
    targets: [.target(name: "KmpPermissionCellularPlanBridge")],
    swiftLanguageModes: [.v5]
)
