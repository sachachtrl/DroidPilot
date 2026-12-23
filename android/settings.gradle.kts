pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "DroidPilot"

include(":app", ":core", ":collectors:apps", ":collectors:battery", ":collectors:device", ":collectors:network", ":collectors:security")
include(":integrations:shizuku")
include(":report")
