pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
    }
}

rootProject.name = "WidgetX"

include(
    ":app",
    ":core",
    ":core-ui",
    ":core-database",
    ":core-network",
    ":widget-engine",
    ":widget-renderer",
    ":widget-library",
    ":widget-builder",
    ":ai-designer",
    ":widget-host-integration",
    ":data-integrations",
)
