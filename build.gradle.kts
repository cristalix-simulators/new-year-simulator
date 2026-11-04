plugins {
    java
    alias(libs.plugins.deployment)
}

allprojects {
    group = "dev.jhonnik.newyear"
    version = "1.0.0-SNAPSHOT"

    apply {
        plugin("java")
    }

    repositories {
        mavenLocal()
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

// mod and plugin always build from clean.
configure(subprojects.filter { it.name in listOf("mod", "plugin") }) {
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
