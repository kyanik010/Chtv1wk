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

rootProject.name = "NovaStreamIPTV"

include(
    ":app",
    ":core:common",
    ":core:model",
    ":core:designsystem",
    ":core:database",
    ":core:datastore",
    ":core:network",
    ":core:player-api",
    ":core:player-media3",
    ":core:player-mpv",
    ":data:accounts",
    ":data:epg",
    ":data:metadata",
    ":data:profiles",
    ":feature:onboarding",
    ":feature:profiles",
    ":feature:home",
    ":feature:live",
    ":feature:epg",
    ":feature:vod",
    ":feature:search",
    ":feature:player",
    ":feature:settings",
    ":testing",
)
