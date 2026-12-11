@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    `maven-publish`
}

kotlin {
    explicitApi()

    iosArm64()
    iosSimulatorArm64()

    swiftPMDependencies {
        // Local while developing; the published artifacts must point at the git package, because a
        // local path is absolute and would not resolve on another machine.
        val remote = providers.gradleProperty("kmpPermission.swiftPackageUrl").orNull
        if (remote == null) {
            localSwiftPackage(
                directory = rootProject.layout.projectDirectory,
                products = listOf("KmpPermissionCriticalMessagingBridge"),
            )
        } else {
            swiftPackage(
                url = url(remote),
                version = exact(project.version.toString()),
                products = listOf(product("KmpPermissionCriticalMessagingBridge")),
            )
        }
    }

    android {
        namespace = "dev.lowtide.permission.criticalmessaging"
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
