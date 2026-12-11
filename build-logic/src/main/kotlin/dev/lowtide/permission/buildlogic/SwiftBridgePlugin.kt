package dev.lowtide.permission.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.konan.target.KonanTarget

/**
 * `kmp-permission.swift-bridge`: compiles a module's own Swift package into a static library and
 * ships it inside the module's cinterop klib, so an app that depends on the module needs no Swift
 * Package Manager, CocoaPods or Xcode project change. The same approach as RevenueCat's KMP SDK 3
 * (https://www.revenuecat.com/blog/engineering/kmp-swift-gradle).
 *
 * Per iOS target:
 * 1. [SwiftBridgeBuildTask] compiles `<module>/swift/Sources/<Module>` for the target's triple, emits the
 *    Objective-C header Swift generates for the `@objc` API, and archives the objects into
 *    `lib<Module>.a` next to a module map.
 * 2. [SwiftBridgeDefTask] writes the cinterop `.def`: `staticLibraries` embeds that archive into the
 *    klib, `linkerOpts` add the Swift runtime search paths and weak-link the system frameworks the
 *    bridge only uses behind `#available`.
 * 3. A `swiftBridge` cinterop reads the header; Kotlin imports the bindings from [packageName].
 *
 * Every module keeps its Swift package to itself: an app links only the bridges of the permissions
 * it uses, so App Store Connect never sees a framework (and asks for its usage key) the app does not
 * touch.
 */
public class SwiftBridgePlugin : Plugin<Project> {

    override fun apply(project: Project): Unit = with(project) {
        val bridge = extensions.create("swiftBridge", SwiftBridgeExtension::class.java)
        bridge.packageDirectory.convention(layout.projectDirectory.dir("swift"))
        bridge.weakFrameworks.convention(emptyList())

        pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            val kotlin = extensions.getByType(KotlinMultiplatformExtension::class.java)
            kotlin.targets.withType(KotlinNativeTarget::class.java).configureEach {
                val apple = AppleTarget.of(konanTarget) ?: return@configureEach
                configureBridge(this, apple, bridge)
            }
        }
    }

    private fun Project.configureBridge(
        target: KotlinNativeTarget,
        apple: AppleTarget,
        bridge: SwiftBridgeExtension,
    ) {
        val name = target.name.replaceFirstChar(Char::uppercase)
        val outputDir = layout.buildDirectory.dir("swift-bridge/${target.konanTarget.name}")
        val sources = fileTree(bridge.packageDirectory) {
            // What Xcode or `swift build` leave behind when the package is opened on its own.
            exclude(".build/**", ".swiftpm/**", "*.xcodeproj/**")
        }

        val build = tasks.register("compileSwiftBridge$name", SwiftBridgeBuildTask::class.java) {
            group = "build"
            description = "Compiles the Swift bridge of ${project.path} for ${target.name}."
            this.sources.from(bridge.packageDirectory.zip(bridge.moduleName) { dir, module -> dir.dir("Sources/$module") })
            moduleName.set(bridge.moduleName)
            triple.set(apple.triple)
            sdk.set(apple.sdk)
            this.outputDir.set(outputDir)
        }

        val def = tasks.register("generateSwiftBridgeDef$name", SwiftBridgeDefTask::class.java) {
            group = "build"
            description = "Writes the cinterop definition of ${project.path}'s Swift bridge for ${target.name}."
            compiled.from(build.flatMap { it.outputDir })
            moduleName.set(bridge.moduleName)
            packageName.set(bridge.packageName)
            weakFrameworks.set(bridge.weakFrameworks)
            toolchainSubdirectory.set(apple.sdk)
            defFile.set(layout.buildDirectory.file("swift-bridge/def/${target.konanTarget.name}.def"))
        }

        target.compilations.getByName("main").cinterops.create("swiftBridge") {
            definitionFile.set(def.flatMap { it.defFile })
            extraOpts("-libraryPath", outputDir.get().asFile.absolutePath)
            compilerOpts("-fmodules", "-I", outputDir.get().asFile.absolutePath)
            tasks.named(interopProcessingTaskName).configure {
                // The archive and header are not declared inputs: their hash in the .def reruns
                // cinterop whenever they change, as RevenueCat found more reliable.
                dependsOn(build, def)
            }
        }
    }
}

/** The `swiftBridge { }` block of a module with a Swift bridge. */
public abstract class SwiftBridgeExtension {

    /** The Swift module, and the SwiftPM target in `swift/Package.swift`: `KmpPermissionAlarmBridge`. */
    public abstract val moduleName: Property<String>

    /** The Kotlin package of the generated bindings: `dev.lowtide.permission.alarm.bridge`. */
    public abstract val packageName: Property<String>

    /**
     * System frameworks newer than the iOS 15 deployment target, passed as `-weak_framework` when
     * Kotlin/Native links the binary itself (a dynamic framework, a test executable).
     *
     * When the app's Kotlin framework is static, Xcode does the final link and these options are
     * not applied. That case is covered by Swift itself: `swiftc` autolinks every imported framework
     * and marks each symbol newer than the deployment target as a weak reference, and `ld` turns a
     * framework whose symbols are all weak into a weak load command. The Swift side must therefore
     * reach these frameworks only behind `#available`.
     */
    public abstract val weakFrameworks: ListProperty<String>

    /** The Swift package directory. Default: `swift` in the module. */
    public abstract val packageDirectory: DirectoryProperty
}

/**
 * The Kotlin/Native Apple targets this library builds, with their Swift triple and SDK. The triple
 * carries the library's iOS 15 deployment target.
 */
internal enum class AppleTarget(val triple: String, val sdk: String) {
    IosArm64("arm64-apple-ios15.0", "iphoneos"),
    IosSimulatorArm64("arm64-apple-ios15.0-simulator", "iphonesimulator"),
    IosX64("x86_64-apple-ios15.0-simulator", "iphonesimulator"),
    ;

    companion object {
        fun of(target: KonanTarget): AppleTarget? = when (target) {
            KonanTarget.IOS_ARM64 -> IosArm64
            KonanTarget.IOS_SIMULATOR_ARM64 -> IosSimulatorArm64
            KonanTarget.IOS_X64 -> IosX64
            else -> null
        }
    }
}
