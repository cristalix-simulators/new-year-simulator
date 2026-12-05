import dev.matswuuu.deployment.SftpUpload

plugins {
    java
    alias(libs.plugins.deployment)
}

val testServerCount = providers.gradleProperty("serverCount").map { value ->
    requireNotNull(value.toIntOrNull()?.takeIf { it > 0 }) {
        "serverCount must be a positive integer"
    }
}.getOrElse(1)

subprojects {
    if (name in listOf("plugin", "mod")) {
        pluginManager.withPlugin("dev.matswuuu.deployment") {
            val primaryUpload = tasks.named<SftpUpload>("uploadToTest")
            for (serverIndex in 2..testServerCount) {
                val extraUpload = tasks.register<SftpUpload>("uploadToTestServer$serverIndex") {
                    group = "deployment"
                    description = "Uploads the artifact to test game server $serverIndex."
                    dependsOn(primaryUpload)
                    files.from(primaryUpload.map { it.files })
                    remotePath.set(primaryUpload.flatMap { it.remotePath }.map { path ->
                        require("/game-server/" in path) { "Unexpected primary upload path: $path" }
                        path.replace("/game-server/", "/game-server-$serverIndex/")
                    })
                    intoDirectory.set(primaryUpload.flatMap { it.intoDirectory })
                    host.set(primaryUpload.flatMap { it.host })
                    port.set(primaryUpload.flatMap { it.port })
                    user.set(primaryUpload.flatMap { it.user })
                    identity.set(primaryUpload.flatMap { it.identity })
                    passphrase.set(primaryUpload.flatMap { it.passphrase })
                    knownHosts.set(primaryUpload.flatMap { it.knownHosts })
                    strictHostKeyChecking.set(primaryUpload.flatMap { it.strictHostKeyChecking })
                }
                rootProject.tasks.named("uploadToTest") {
                    dependsOn(extraUpload)
                }
            }
        }
    }
}

// Rebuilds the standalone services from clean and uploads them to the host:
//   ./gradlew uploadServicesToDev
//   ./gradlew uploadServicesToTest
listOf("Dev", "Test").forEach { environment ->
    tasks.register("uploadServicesTo$environment") {
        group = "deployment"
        description = "Rebuilds the services and uploads them to the $environment host."
        dependsOn(":abuse-service:clean", ":abuse-service:uploadTo$environment")
    }
}

allprojects {
    group = "dev.jhonnik.newyear"
    version = "1.0.0-SNAPSHOT"

    apply {
        plugin("java")
    }

    repositories {
        mavenLocal {
            content {
                excludeGroup("dev.matswuuu.simulator")
            }
        }
        mavenCentral()
        maven {
            url = uri("https://repo.c7x.dev/repository/maven-public")
            credentials {
                username = getValue("REPO_USERNAME")
                password = getValue("REPO_PASSWORD")
            }
        }
        maven {
            url = uri("https://maven.google.com")
        }
    }

    configurations.configureEach {
        resolutionStrategy {
            cacheChangingModulesFor(0, "seconds")
        }
    }

    dependencies {
        compileOnly(rootProject.libs.lombok)
        annotationProcessor(rootProject.libs.lombok)
    }

    tasks {
        compileJava {
            options.apply {
                encoding = "UTF-8"
                compilerArgs.add("-Xlint:-options")
                compilerArgs.add("-Xlint:unchecked")
                compilerArgs.add("-Xlint:deprecation")
            }
        }

        jar {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
            from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
        }
    }
}

// The mods and plugins always build from clean.
configure(subprojects.filter { it.name in listOf("mod", "plugin", "event-mod", "event-plugin") }) {
    val clean = tasks.named("clean")
    tasks.named("build") { dependsOn(clean) }
    tasks.configureEach { if (name != "clean") mustRunAfter(clean) }
}

fun getValue(key: String): String {
    return providers.gradleProperty(key)
        .map { it.split(",") }.get()
        .firstNotNullOfOrNull {
                key -> System.getenv(key) ?: findProperty(key) as? String
        } ?: throw IllegalArgumentException("Value not found for keys: keys")
}
