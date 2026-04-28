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

rootProject.name = "GameHunter"

include(":app")

// Core modules
include(":core:ui")
include(":core:network")
include(":core:data")
include(":core:domain")
include(":core:notifications")

// Feature modules
include(":feature:home")
include(":feature:search")
include(":feature:deals")
include(":feature:game-detail")
include(":feature:stores")
include(":feature:wishlist")
include(":feature:collection")
include(":feature:my-list")
include(":feature:settings")
include(":feature:free-games")
include(":feature:media-viewer")
include(":feature:events")
