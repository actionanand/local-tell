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
        providers.gradleProperty("arDropboxSyncMaven").orNull?.let { candidate ->
            exclusiveContent {
                forRepository { maven { url = uri(candidate) } }
                filter { includeGroup("io.github.actionanand.ar") }
            }
        }
        // Optional AR Dropbox Sync distribution; never query JitPack for unrelated groups.
        maven("https://jitpack.io") {
            content { includeGroup("com.github.actionanand.ar-dropbox-sync") }
        }
    }
}

rootProject.name = "LocalTell"
include(":app")
