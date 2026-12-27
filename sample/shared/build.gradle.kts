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
        withHostTest { isIncludeAndroidResources = true }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":permission-core"))
            api(project(":permission-ui-compose"))
            // The screen lists every permission the library publishes, so the sample links all
            // their modules.
            api(project(":permission-camera"))
            api(project(":permission-microphone"))
            api(project(":permission-notifications"))
            api(project(":permission-location"))
            api(project(":permission-photos"))
            api(project(":permission-contacts"))
            api(project(":permission-calendar"))
            api(project(":permission-reminders"))
            api(project(":permission-bluetooth"))
            api(project(":permission-motion"))
            api(project(":permission-media-library"))
            api(project(":permission-speech"))
            api(project(":permission-tracking"))
            api(project(":permission-phone"))
            api(project(":permission-sms"))
            api(project(":permission-call-log"))
            api(project(":permission-body-sensors"))
            api(project(":permission-nearby-wifi"))
            api(project(":permission-siri"))
            api(project(":permission-focus"))
            api(project(":permission-homekit"))
            api(project(":permission-health"))
            api(project(":permission-storage"))
            api(project(":permission-ranging"))
            api(project(":permission-local-network"))
            api(project(":permission-biometrics"))
            api(project(":permission-personal-voice"))
            api(project(":permission-game-center"))
            api(project(":permission-image-capture"))
            api(project(":permission-wallet"))
            api(project(":permission-sensorkit"))
            api(project(":permission-safety"))
            api(project(":permission-cellular-plan"))
            api(project(":permission-alarm"))
            api(project(":permission-workout"))
            api(project(":permission-finance"))
            api(project(":permission-screen-time"))
            api(project(":permission-critical-messaging"))
            api(project(":permission-trust-insights"))
            api(project(":permission-wifi-sharing"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
        // Here because this is the one module that links every permission.
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.junit)
            implementation(libs.robolectric)
        }
    }
}

// Every Android version from minSdk on is loaded into one process; the usual 512 MB is not enough.
tasks.withType<Test>().configureEach { maxHeapSize = "3g" }
