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

    android {
        namespace = "dev.lowtide.permission"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        // Robolectric tests build Activities, so they need the merged manifest and resources.
        withHostTest { isIncludeAndroidResources = true }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            // Only the annotations: they sit on public types, so every consumer's Compose
            // compiler reads them. No Compose runtime or compiler plugin here.
            api(libs.compose.runtimeAnnotation)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            // The plain Activity artifact, not activity-compose: this module has no Compose.
            implementation(libs.androidx.activity)
            implementation(libs.kotlinx.coroutines.android)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
        }
    }

    sourceSets.all {
        // The permission modules, the Android hook and this module's tests read `Permission.handler`;
        // app code that has not opted in to PermissionModuleApi still cannot reach it.
        languageSettings.optIn("dev.lowtide.permission.PermissionModuleApi")
    }
}
