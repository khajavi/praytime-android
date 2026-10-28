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

rootProject.name = "praytime-widget"

includeBuild("../../kotlin/praytime")

include(":core-astro")
include(":core-model")
include(":core-data")
include(":core-ui")
include(":feature-widget")
include(":app")
