// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "KotlinMultiplatformLinkedPackage",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "KotlinMultiplatformLinkedPackage",
      type: .none,
      targets: ["KotlinMultiplatformLinkedPackage"]
    )
  ],
  dependencies: [
    .package(path: "subpackages/_permission_alarm"),
    .package(path: "subpackages/_permission_workout"),
    .package(path: "subpackages/_permission_finance"),
    .package(path: "subpackages/_permission_screen_time"),
    .package(path: "subpackages/_permission_critical_messaging"),
    .package(path: "subpackages/_permission_trust_insights")
  ],
  targets: [
    .target(
      name: "KotlinMultiplatformLinkedPackage",
      dependencies: [
        .product(name: "_permission_alarm", package: "_permission_alarm"),
        .product(name: "_permission_workout", package: "_permission_workout"),
        .product(name: "_permission_finance", package: "_permission_finance"),
        .product(name: "_permission_screen_time", package: "_permission_screen_time"),
        .product(name: "_permission_critical_messaging", package: "_permission_critical_messaging"),
        .product(name: "_permission_trust_insights", package: "_permission_trust_insights")
      ]
    )
  ]
)
