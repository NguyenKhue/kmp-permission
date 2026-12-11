// swift-tools-version: 6.0

// The Swift half of permission-alarm. AlarmKit has no Objective-C API, so KPAlarmBridge exposes
// what the Kotlin handler needs through @objc. Gradle (kmp-permission.swift-bridge) builds this
// target into a static library inside the module's klib; open this folder in Xcode to edit it.
//
// iOS 15 like the rest of the library: AlarmKit is reached only behind #available and weak-linked.

import PackageDescription

let package = Package(
    name: "KmpPermissionAlarmBridge",
    platforms: [.iOS(.v15)],
    products: [.library(name: "KmpPermissionAlarmBridge", type: .static, targets: ["KmpPermissionAlarmBridge"])],
    targets: [.target(name: "KmpPermissionAlarmBridge")],
    swiftLanguageModes: [.v5]
)
