pluginManagement {
    repositories {
        gradlePluginPortal()

        maven {
            url = uri("https://repo.c7x.dev/repository/maven-public/")

            credentials {
                username = System.getenv("C7X_USERNAME")
                password = System.getenv("C7X_PASSWORD")
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "new-year-simulator"

include("plugin")
include("commons")
include("mod")