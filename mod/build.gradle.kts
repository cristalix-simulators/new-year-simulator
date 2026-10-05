import dev.matswuuu.bundler.BundleTask

plugins {
    alias(libs.plugins.advanced.bundler)
}


ext {
    set("sourcePath", "${name}-bundle-${version}.jar")
    set("outputPath", "game-server/mods/Simulator-mod.jar")
}

java {
    targetCompatibility = JavaVersion.VERSION_1_8
    sourceCompatibility = JavaVersion.VERSION_1_8
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

bundle {
    modName = "NewYearSimulator"
    mainClass = "dev.jhonnik.newyear.NewYearSimulatorMod"
    author = "jhonnik"
    asyncModLoad = true
    modVersion = version.toString()

    obfuscate = true
    shrink = true
    optimizationPasses = 10

    keepEntryPoint = true
    keepSyntheticMembers = false
    repairBrokenMembers = true
    keepFieldNames = true
    keepParameterNames = false

    adaptClassStrings = true
    allowAccessModification = true
    overloadAggressively = true

    dontWarn = listOf(
        "dev.xdark.feder.**",
        "gg.cristalix.enginex.render.util.GLUtils",
        "jakarta.**"
    )
    dontNote = listOf("jakarta.**")
}

dependencies {
    implementation(project(":commons"))
    implementation("dev.matswuuu.simulator:mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:pet-mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:aura-mod:1.0.0-SNAPSHOT")
}

tasks {
    named<BundleTask>("bundle") {
        platformJars.from(configurations.runtimeClasspath)
    }

    check {
        dependsOn("lambdaBootstrapCheck")
    }

    compileJava {
        dependsOn("clean")
    }

    build {
        dependsOn(":commons:jar")
        dependsOn("bundle")
        bundle.get()
    }

    jar {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
}

