plugins {
    java
    id("dev.matswuuu.deployment")
}

java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation(project(":abuse-payload"))
    implementation(rootProject.libs.simulator.base.service)
}

// Standalone service jar: Core libraries are excluded except the microservice platform, like the core services.
val serviceJar = tasks.register<Jar>("serviceJar") {
    group = "build"
    archiveFileName.set("app.jar")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    manifest {
        attributes["Main-Class"] = "dev.jhonnik.newyear.abuse.Main"
    }
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")

    from(sourceSets.main.get().output)
    from(
        configurations.runtimeClasspath.get()
            .filterNot { file -> file.path.contains("ru.cristalix.core") }
            .map { file -> if (file.isDirectory) file else zipTree(file) }
    )
    from(
        configurations.runtimeClasspath.get()
            .filter { it.name.contains("microservice") }
            .map { zipTree(it) }
    ) {
        exclude("com/fasterxml/jackson/**")
    }
}

// A clean always finishes before any other task of this module starts, parallel builds would race it otherwise.
val clean = tasks.named("clean")
tasks.configureEach {
    if (name != "clean") {
        mustRunAfter(clean)
    }
}

tasks {
    jar {
        enabled = false
    }

    build {
        dependsOn(serviceJar)
    }
}

deployment {
    artifact = serviceJar.flatMap { it.archiveFile }
    remotePath = "abuse-service/app.jar"
}
