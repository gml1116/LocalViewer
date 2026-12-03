pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        maven("https://jitpack.io") {
            content { includeGroup("com.github.thegrizzlylabs") }
        }
    }
}

plugins {
    id("com.android.settings") version "9.5.1"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

android {
    compileSdk = 37
    minSdk = 31
    targetSdk = 37
    ndkVersion = "29.0.14206865"
    buildToolsVersion = "37.0.0"
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
enableFeaturePreview("STABLE_CONFIGURATION_CACHE")
rootProject.name = "EhViewer"
include(":app")
include(":media3-ffmpeg")
include(":benchmark")
include(":core:common")
include(":core:data")
include(":core:i18n")
include(":core:ui")

// Compile Next Player's playback code into this APK; no external player app is required.
includeBuild("nextplayer") {
    dependencySubstitution {
        substitute(module("dev.anilbeesetti.nextplayer:embedded-player"))
            .using(project(":feature:player"))
    }
}
