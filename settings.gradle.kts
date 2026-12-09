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
        // Optional AR Dropbox Sync distribution; never query JitPack for unrelated groups.
        maven("https://jitpack.io") {
            content { includeGroup("com.github.actionanand.ar-dropbox-sync") }
        }
    }
}

rootProject.name = "LocalTell"
include(":app")
