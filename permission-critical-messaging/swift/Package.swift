// swift-tools-version: 6.0

// The Swift half of permission-critical-messaging. Critical messaging (MSCriticalSMSMessenger) is Swift only, so KPCriticalMessagingBridge exposes
// what the Kotlin handler needs through @objc. Gradle (kmp-permission.swift-bridge) builds this
// target into a static library inside the module's klib; open this folder in Xcode to edit it.
//
// iOS 15 like the rest of the library; the frameworks it uses exist on every supported OS.

import PackageDescription

let package = Package(
    name: "KmpPermissionCriticalMessagingBridge",
    platforms: [.iOS(.v15)],
    products: [.library(name: "KmpPermissionCriticalMessagingBridge", type: .static, targets: ["KmpPermissionCriticalMessagingBridge"])],
    targets: [.target(name: "KmpPermissionCriticalMessagingBridge")],
    swiftLanguageModes: [.v5]
)
