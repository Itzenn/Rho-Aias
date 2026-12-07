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
include(":studio-app")
include(":webview-template")

// Disable git properties globally
configure<SettingsExtension> {
    settings.gradle.properties["git.properties.enabled"] = false
    settings.gradle.properties["org.gradle.project.disableGitProperties"] = true
    settings.gradle.properties["android.disableGitProperties"] = true
}