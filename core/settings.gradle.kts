pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral() }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}

// Pure-Kotlin engines. Standalone build (buildable anywhere: `cd core && ../gradlew test`)
// and included by the root Android build.
rootProject.name = "core"
include(":money", ":ledger", ":backup")
