// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_permission_alarm",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "_permission_alarm",
      type: .none,
      targets: ["_permission_alarm"]
    )
  ],
  dependencies: [
    .package(
      path: "../../../../.."
    )
  ],
  targets: [
    .target(
      name: "_permission_alarm",
      dependencies: [
        .product(
          name: "KmpPermissionAlarmBridge",
          package: "kmp-permission"
        )
      ]
    )
  ]
)
