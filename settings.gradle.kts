pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "kmp-permission"

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":permission-core")
include(":permission-ui-compose")
include(":permission-camera")
include(":permission-microphone")
include(":permission-notifications")
include(":permission-location")
include(":permission-photos")
include(":permission-contacts")
include(":permission-calendar")
include(":permission-reminders")
include(":permission-bluetooth")
include(":permission-motion")
include(":permission-media-library")
include(":permission-speech")
include(":permission-tracking")
include(":permission-phone")
include(":permission-sms")
include(":permission-call-log")
include(":permission-body-sensors")
include(":permission-nearby-wifi")

// Example app: consumes the libraries as project dependencies, never published.
include(":sample:shared")
include(":sample:androidApp")
