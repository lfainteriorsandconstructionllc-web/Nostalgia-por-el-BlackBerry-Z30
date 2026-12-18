pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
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

rootProject.name = "BBZ30PhoneSuite"
include(
    ":app",
    ":design-system",
    ":launcher-flow",
    ":app-settings-panel",
    ":app-calculator",
    ":app-clock",
    ":app-remember",
    ":app-hub",
    ":app-calendar",
    ":app-file-manager",
    ":app-contacts-phone",
    ":app-media",
    ":app-browser-shell"
)
