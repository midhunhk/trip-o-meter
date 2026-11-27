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
        // lib-aeapps is published on JitPack
        maven("https://jitpack.io") {
            content { includeGroup("com.github.midhunhk.lib-aeapps") }
        }
    }
}

rootProject.name = "trip-o-meter"

include(":app")
