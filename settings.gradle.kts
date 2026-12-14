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
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google\\.android.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "mahdi-finance"

include(":core:money")
include(":core:ledger")

// The Android module needs the Android SDK and Google Maven. It is included when an SDK
// is configured (CI), or explicitly with -Pmahdi.android=true; pure-JVM modules build anywhere.
val sdkConfigured = System.getenv("ANDROID_HOME") != null ||
    System.getenv("ANDROID_SDK_ROOT") != null ||
    file("local.properties").let { it.exists() && it.readText().contains("sdk.dir") }
val androidFlag = providers.gradleProperty("mahdi.android").orNull
if (androidFlag?.toBoolean() ?: sdkConfigured) {
    include(":app")
}
