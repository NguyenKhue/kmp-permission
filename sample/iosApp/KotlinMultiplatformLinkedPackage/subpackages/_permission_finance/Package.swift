// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_permission_finance",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "_permission_finance",
      type: .none,
      targets: ["_permission_finance"]
    )
  ],
  dependencies: [
    .package(
      path: "../../../../.."
    )
  ],
  targets: [
    .target(
      name: "_permission_finance",
      dependencies: [
        .product(
          name: "KmpPermissionFinanceBridge",
          package: "kmp-permission"
        )
      ]
    )
  ]
)
