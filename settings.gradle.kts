pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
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

// Cada módulo vive en <carpeta>/app (ahí están src/ y proguard-rules.pro)
include(":studio-app")
project(":studio-app").projectDir = file("studio-app/app")
include(":webview-template")
project(":webview-template").projectDir = file("webview-template/app")
