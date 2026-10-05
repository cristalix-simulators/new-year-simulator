import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    `java-library`
    alias(libs.plugins.shadow)
}

ext {
    set("sourcePath", "${project.name}-${project.version}.jar")
    set("outputPath", "game-server/plugins/NewYear.jar")
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25

    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("--enable-preview")
}

dependencies {
    api(project(":commons"))

    api(libs.simulator.plugin)
    api(libs.simulator.pet.plugin)
    api(libs.simulator.aura.plugin)

    compileOnly(libs.bukkit.api) {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }

    compileOnly(libs.diamondpaper)
}

configurations.runtimeClasspath {
    exclude(group = "ru.cristalix.core", module = "bukkit-api")
    exclude(group = "ru.cristalix.core", module = "custom-blocks")
    exclude(group = "gg.cristalix", module = "diamondpaper")
}

tasks {
    jar {
        enabled = false
    }

    named<ShadowJar>("shadowJar") {
        archiveFileName.set("${project.name}-${project.version}.jar")
        archiveClassifier.set("")

        mergeServiceFiles()

        val relocatedPackage = "${project.group}.lib"

        relocate("com.fasterxml", "$relocatedPackage.com.fasterxml")
        relocate("tools.jackson", "$relocatedPackage.tools.jackson")
        relocate("jakarta", "$relocatedPackage.jakarta")
    }

    build {
        dependsOn(shadowJar)
    }
}