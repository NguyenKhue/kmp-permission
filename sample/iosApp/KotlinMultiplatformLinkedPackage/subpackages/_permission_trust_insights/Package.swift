// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_permission_trust_insights",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "_permission_trust_insights",
      type: .none,
      targets: ["_permission_trust_insights"]
    )
  ],
  dependencies: [
    .package(
      path: "../../../../.."
    )
  ],
  targets: [
    .target(
      name: "_permission_trust_insights",
      dependencies: [
        .product(
          name: "KmpPermissionTrustInsightsBridge",
          package: "kmp-permission"
        )
      ]
    )
  ]
)
