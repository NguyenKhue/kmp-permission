// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_permission_workout",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "_permission_workout",
      type: .none,
      targets: ["_permission_workout"]
    )
  ],
  dependencies: [
    .package(
      path: "../../../../.."
    )
  ],
  targets: [
    .target(
      name: "_permission_workout",
      dependencies: [
        .product(
          name: "KmpPermissionWorkoutBridge",
          package: "kmp-permission"
        )
      ]
    )
  ]
)
