import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    `java-library`
    alias(libs.plugins.shadow)
    id("dev.matswuuu.deployment")
}

deployment {
    artifact = tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    remotePath = "event-server/plugins/app-plugin.jar"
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
    implementation(project(":commons"))
    implementation(project(":event-commons"))
    implementation(project(":abuse-payload"))

    implementation(rootProject.libs.simulator.event.plugin) {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }

    compileOnly(rootProject.libs.bukkit.api) {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }

    compileOnly(rootProject.libs.diamondpaper)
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
