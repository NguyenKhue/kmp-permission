// swift-tools-version: 6.0

// The Swift half of permission-sensorkit: the names of the sensors that came with iOS 27, for which
// Kotlin has bindings only from 2.5 on. Everything else in the module calls SensorKit from Kotlin.
// Gradle (kmp-permission.swift-bridge) builds this target into a static library inside the klib.

import PackageDescription

let package = Package(
    name: "KmpPermissionSensorKitBridge",
    platforms: [.iOS(.v15)],
    products: [.library(name: "KmpPermissionSensorKitBridge", type: .static, targets: ["KmpPermissionSensorKitBridge"])],
    targets: [.target(name: "KmpPermissionSensorKitBridge")],
    swiftLanguageModes: [.v5]
)
