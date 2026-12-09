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
rootProject.name = "Hadith"
include(":core")
include(":data")
include(":ui")
include(":feature-reading")
include(":feature-search")
include(":feature-browse")
include(":feature-settings")
include(":tools")
include(":app")
include(":benchmark")
