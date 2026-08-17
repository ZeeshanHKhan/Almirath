pluginManagement {
    repositories {
        google { content { includeGroupByRegex("com\\.android.*"); includeGroupByRegex("androidx.*"); includeGroupByRegex("com\\.google.*") } }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}

rootProject.name = "faraid-android"

// Six modules. The two that matter most are :core and :engine — both pure Kotlin/JVM, so the whole
// rule surface is testable in milliseconds without an emulator.
include(":core")             // exact arithmetic + domain model      (Kotlin/JVM)
include(":engine")           // the inheritance rules                (Kotlin/JVM)
include(":testing-fixtures") // the scholar-review golden corpus     (Kotlin/JVM)
include(":data")             // Room, DataStore, report export       (Android library)
include(":feature")          // Compose screens and ViewModels       (Android library)
include(":app")              // navigation, DI wiring, theme         (Android application)
