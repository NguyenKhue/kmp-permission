// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_permission_critical_messaging",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "_permission_critical_messaging",
      type: .none,
      targets: ["_permission_critical_messaging"]
    )
  ],
  dependencies: [
    .package(
      path: "../../../../.."
    )
  ],
  targets: [
    .target(
      name: "_permission_critical_messaging",
      dependencies: [
        .product(
          name: "KmpPermissionCriticalMessagingBridge",
          package: "kmp-permission"
        )
      ]
    )
  ]
)
