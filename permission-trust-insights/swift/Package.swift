// swift-tools-version: 6.0

// The Swift half of permission-trust-insights. TrustInsights has no Objective-C API, so KPTrustInsightsBridge exposes
// what the Kotlin handler needs through @objc. Gradle (kmp-permission.swift-bridge) builds this
// target into a static library inside the module's klib; open this folder in Xcode to edit it.
//
// iOS 15 like the rest of the library; TrustInsights is reached only behind #available and weak-linked.

import PackageDescription

let package = Package(
    name: "KmpPermissionTrustInsightsBridge",
    platforms: [.iOS(.v15)],
    products: [.library(name: "KmpPermissionTrustInsightsBridge", type: .static, targets: ["KmpPermissionTrustInsightsBridge"])],
    targets: [.target(name: "KmpPermissionTrustInsightsBridge")],
    swiftLanguageModes: [.v5]
)
