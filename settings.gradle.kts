pluginManagement {
    fun getValue(key: String): String {
        return providers.gradleProperty(key)
            .map { it.split(",") }.get()
            .firstNotNullOfOrNull {
                    key -> System.getenv(key) ?: settings.extra[key] as? String
            } ?: throw IllegalArgumentException("Value not found for keys: keys")
    }

    repositories {
        mavenLocal()
        gradlePluginPortal()
        maven {
            url = uri("https://repo.c7x.dev/repository/maven-public/")
            credentials {
                username = getValue("REPO_USERNAME")
                password = getValue("REPO_PASSWORD")
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "new-year-simulator"
listOf("plugin", "mod", "commons", "abuse-payload", "abuse-service", "client-commons", "event-commons", "event-plugin", "event-mod")
    .filter { file(it).isDirectory }
    .forEach { include(it) }
