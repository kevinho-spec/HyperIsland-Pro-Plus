pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Espejo público de Maven Central (Google) PRIMERO: repo.maven.apache.org responde 429
        // de forma intermitente en runners de GitHub y Gradle no cae al siguiente repo con 429.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        // Segundo espejo (Aliyun) porque el de Google no replica todos los grupos (p. ej.
        // io.github.takahirom.roborazzi devuelve 404 allí) y Maven Central responde 429 a los
        // runners de GitHub de forma intermitente.
        maven("https://maven.aliyun.com/repository/central")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        maven("https://maven.aliyun.com/repository/central")
        mavenCentral()
    }
}

rootProject.name = "HyperIslandProPlus"
include(":app")
