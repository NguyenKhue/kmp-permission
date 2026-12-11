// swift-tools-version: 6.0

// The Swift half of permission-finance. FinanceKit has no Objective-C API, so KPFinanceBridge exposes
// what the Kotlin handler needs through @objc. Gradle (kmp-permission.swift-bridge) builds this
// target into a static library inside the module's klib; open this folder in Xcode to edit it.
//
// iOS 15 like the rest of the library; FinanceKit is reached only behind #available and weak-linked.

import PackageDescription

let package = Package(
    name: "KmpPermissionFinanceBridge",
    platforms: [.iOS(.v15)],
    products: [.library(name: "KmpPermissionFinanceBridge", type: .static, targets: ["KmpPermissionFinanceBridge"])],
    targets: [.target(name: "KmpPermissionFinanceBridge")],
    swiftLanguageModes: [.v5]
)
