plugins {
    `kotlin-dsl`
}

dependencies {
    // compileOnly: the modules apply the Kotlin plugin themselves (alias in their plugins block),
    // so this build must not put a second copy of it on their classpath.
    compileOnly("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
}

gradlePlugin {
    plugins {
        register("swiftBridge") {
            id = "kmp-permission.swift-bridge"
            implementationClass = "dev.lowtide.permission.buildlogic.SwiftBridgePlugin"
        }
    }
}
