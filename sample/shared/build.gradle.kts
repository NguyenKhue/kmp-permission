import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The example app's shared code: the demo screen (commonMain) plus the platform entry points.
// It depends on the libraries as projects, so a change in :permission-core or
// :permission-ui-compose shows up in the app on the next build, with nothing published.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SampleShared"
            isStatic = true
        }
    }

    android {
        namespace = "dev.lowtide.permission.sample.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":permission-core"))
            api(project(":permission-ui-compose"))
            // The screen lists the four permissions, so the sample links their modules.
            api(project(":permission-camera"))
            api(project(":permission-microphone"))
            api(project(":permission-notifications"))
            api(project(":permission-location"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
    }
}
