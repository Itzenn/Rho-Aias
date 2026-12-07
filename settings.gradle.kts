pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("com.android.application") version "8.3.0"
        id("org.jetbrains.kotlin.android") version "1.9.20"
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Rho-Aias"
include(":studio-app")
include(":webview-template")

// Disable Git properties plugin globally
allprojects {
    configurations.all {
        resolutionStrategy.dependencySubstitution {
            substitute(module("org.gradle:git")) with module("org.gradle:empty-module") because "Disable git properties plugin"
        }
    }
}