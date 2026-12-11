// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_permission_screen_time",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "_permission_screen_time",
      type: .none,
      targets: ["_permission_screen_time"]
    )
  ],
  dependencies: [
    .package(
      path: "../../../../.."
    )
  ],
  targets: [
    .target(
      name: "_permission_screen_time",
      dependencies: [
        .product(
          name: "KmpPermissionScreenTimeBridge",
          package: "kmp-permission"
        )
      ]
    )
  ]
)
