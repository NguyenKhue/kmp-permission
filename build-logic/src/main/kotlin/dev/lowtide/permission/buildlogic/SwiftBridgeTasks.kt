package dev.lowtide.permission.buildlogic

import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations

/**
 * Compiles one Swift bridge for one Apple target into `lib<Module>.a`, its `<Module>-Swift.h` and a
 * `module.modulemap` that exposes the header to cinterop.
 *
 * `swiftc` directly rather than `swift build`: a bridge is a single target with no dependencies,
 * and since Xcode 27 `swift build` runs the new build engine, which ignores `--triple` for iOS and
 * builds for the Mac. `Package.swift` stays the way to open the bridge in Xcode.
 *
 * Optimized, whole-module: the bridges are a few dozen lines, and one configuration keeps a
 * published klib from carrying whichever archive a debug build left behind.
 */
public abstract class SwiftBridgeBuildTask @Inject constructor(
    private val exec: ExecOperations,
) : DefaultTask() {

    /** The `.swift` files under `swift/Sources/<Module>`. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val sources: ConfigurableFileCollection

    @get:Input
    public abstract val moduleName: Property<String>

    /** `arm64-apple-ios15.0` or `arm64-apple-ios15.0-simulator`. */
    @get:Input
    public abstract val triple: Property<String>

    @get:Input
    public abstract val sdk: Property<String>

    @get:OutputDirectory
    public abstract val outputDir: DirectoryProperty

    @TaskAction
    public fun build() {
        val module = moduleName.get()
        val swiftFiles = sources.asFileTree.files.filter { it.extension == "swift" }.sortedBy { it.path }
        check(swiftFiles.isNotEmpty()) { "No Swift sources for $module: expected .swift files in swift/Sources/$module" }
        val out = outputDir.get().asFile.apply { deleteRecursively(); mkdirs() }

        exec.exec {
            workingDir = out
            commandLine(
                listOf(
                    "xcrun", "--sdk", sdk.get(), "swiftc",
                    "-parse-as-library",
                    "-module-name", module,
                    "-target", triple.get(),
                    "-swift-version", "5",
                    "-O", "-whole-module-optimization",
                    "-emit-library", "-static",
                    "-emit-objc-header", "-emit-objc-header-path", out.resolve("$module-Swift.h").absolutePath,
                    "-o", out.resolve("lib$module.a").absolutePath,
                ) + swiftFiles.map(File::getAbsolutePath),
            )
        }
        out.resolve("module.modulemap").writeText(
            "module $module {\n    header \"$module-Swift.h\"\n    export *\n}\n",
        )
    }
}

/**
 * Writes the cinterop definition of a Swift bridge for one target.
 *
 * The first line is a hash of the compiled archive and header. They are deliberately not inputs of
 * the cinterop task (RevenueCat saw stale-cache failures when they were), so this hash is what makes
 * cinterop, and with it the archive copy inside the klib, rerun. Hashing the output rather than the
 * Swift sources (as RevenueCat does) also catches a change of compiler flags or Xcode.
 */
public abstract class SwiftBridgeDefTask @Inject constructor(
    private val exec: ExecOperations,
) : DefaultTask() {

    /** The output directory of [SwiftBridgeBuildTask]: archive, header and module map. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val compiled: ConfigurableFileCollection

    @get:Input
    public abstract val moduleName: Property<String>

    @get:Input
    public abstract val packageName: Property<String>

    @get:Input
    public abstract val weakFrameworks: ListProperty<String>

    /** `iphoneos` or `iphonesimulator`: where the toolchain keeps this SDK's Swift support libraries. */
    @get:Input
    public abstract val toolchainSubdirectory: Property<String>

    @get:OutputFile
    public abstract val defFile: RegularFileProperty

    @TaskAction
    public fun generate() {
        val module = moduleName.get()
        // …/XcodeDefault.xctoolchain/usr/bin/swift → …/XcodeDefault.xctoolchain/usr
        val toolchain = File(exec.output("xcrun", "--find", "swift")).parentFile.parentFile
        val linkerOpts = buildList {
            // Resolved inside the SDK (-syslibroot), so it holds on every machine.
            add("-L/usr/lib/swift")
            add("-L${toolchain.resolve("lib/swift/${toolchainSubdirectory.get()}")}")
            weakFrameworks.get().forEach { add("-weak_framework"); add(it) }
        }
        defFile.get().asFile.apply { parentFile.mkdirs() }.writeText(
            """
            |# bridgeHash=${bridgeHash()}
            |language = Objective-C
            |package = ${packageName.get()}
            |modules = $module
            |staticLibraries = lib$module.a
            |linkerOpts = ${linkerOpts.joinToString(" ")}
            |
            """.trimMargin(),
        )
    }

    private fun bridgeHash(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        compiled.asFileTree.files.sortedBy { it.invariantSeparatorsPath }.forEach { file ->
            digest.update(file.name.toByteArray())
            digest.update(file.readBytes())
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

private fun ExecOperations.output(vararg command: String): String {
    val stdout = ByteArrayOutputStream()
    exec {
        commandLine(*command)
        standardOutput = stdout
    }
    return stdout.toString().trim()
}
