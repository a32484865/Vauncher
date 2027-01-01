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
rootProject.name = "ValPyen-CarLauncher-CPTEST"
include(":app")
include(":carplay-api")
project(":carplay-api").projectDir = file("modules/carplay-api")
// DiPlay is an optional module: INCLUDE_DIPLAY=0 excludes it (and its
// :common/:shared DiPlay modules) entirely; the launcher then behaves
// exactly as the base version.
if (System.getenv("INCLUDE_DIPLAY") != "0") {
    include(":diplay-module")
    project(":diplay-module").projectDir = file("modules/diplay")
    include(":common")
    include(":shared")
}
