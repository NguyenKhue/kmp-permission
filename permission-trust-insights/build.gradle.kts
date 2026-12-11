import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    `maven-publish`
    id("kmp-permission.swift-bridge")
}

swiftBridge {
    moduleName = "KmpPermissionTrustInsightsBridge"
    packageName = "dev.lowtide.permission.trustinsights.bridge"
    weakFrameworks = listOf("TrustInsights")
}

kotlin {
    explicitApi()

    iosArm64()
    iosSimulatorArm64()


    android {
        namespace = "dev.lowtide.permission.trustinsights"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        // Robolectric tests read the merged manifest and resources.
        withHostTest { isIncludeAndroidResources = true }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":permission-core"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
        }
    }

    sourceSets.all {
        // This module implements Permission.handler and the Android hook for one permission.
        languageSettings.optIn("dev.lowtide.permission.PermissionModuleApi")
    }
}
