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

rootProject.name = "three-quarters-of-null"

include(":app")
include(":core:model")
include(":core:kernel")
include(":runtime:ui")
include(":runtime:data")
include(":runtime:workflow")
include(":runtime:capability")
include(":runtime:permission")
include(":runtime:package")
include(":runtime:mutation")
include(":feature:ai")
include(":feature:automations")
include(":feature:extensions")
include(":feature:control")
