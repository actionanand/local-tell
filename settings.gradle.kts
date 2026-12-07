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
        // Feature CI installs the pinned unpublished AARs into a job-local Maven repository.
        providers.environmentVariable("LOCALTELL_DROPBOX_MAVEN_REPO").orNull?.let { localRepo ->
            exclusiveContent {
                forRepository { maven { url = uri(localRepo) } }
                filter { includeGroup("io.github.actionanand.ar") }
            }
        }
    }
}

// Local Android Studio/Gradle development uses the sibling source checkout instead.
if (providers.environmentVariable("LOCALTELL_DROPBOX_MAVEN_REPO").orNull == null) {
    val source = file(providers.environmentVariable("LOCALTELL_DROPBOX_SYNC_SOURCE")
        .orElse("../ar-dropbox-sync").get())
    require(source.resolve("settings.gradle.kts").isFile) {
        "Clone actionanand/ar-dropbox-sync beside LocalTell, or set LOCALTELL_DROPBOX_SYNC_SOURCE."
    }
    includeBuild(source) {
        dependencySubstitution {
            substitute(module("io.github.actionanand.ar:dropbox-sync")).using(project(":dropbox-sync"))
            substitute(module("io.github.actionanand.ar:dropbox-sync-compose")).using(project(":dropbox-sync-compose"))
            substitute(module("io.github.actionanand.ar:sync-core")).using(project(":sync-core"))
            substitute(module("io.github.actionanand.ar:sync-crypto")).using(project(":sync-crypto"))
        }
    }
}

rootProject.name = "LocalTell"
include(":app")
