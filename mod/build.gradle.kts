import dev.matswuuu.bundler.BundleTask

plugins {
    alias(libs.plugins.advanced.bundler)
    id("dev.matswuuu.deployment")
}

deployment {
    artifact = tasks.named<BundleTask>("bundle").flatMap { it.outputJar }
    remotePath = "game-server/mods/Simulator-mod.jar"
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
    author = "matswuuu, jhonnik"
    asyncModLoad = true
    modVersion = version.toString()

    annotateSerializedNames = true

    obfuscate = true
    shrink = true
    optimizationPasses = 3
    shrinker = "PROGUARD"

    keepEntryPoint = true
    keepSyntheticMembers = false
    repairBrokenMembers = true
    keepFieldNames = false
    keepParameterNames = false

    adaptClassStrings = true
    allowAccessModification = true
    overloadAggressively = true

    proguardRules {
        raw("""
        -keepclassmembers,allowobfuscation class * {
            @com.google.gson.annotations.SerializedName <fields>;
        }
    """.trimIndent())
    }

    repackage = "m"

    keepAttributes = listOf(
        "RuntimeVisibleAnnotations",
        "Signature",
        "InnerClasses",
        "EnclosingMethod"
    )

    dontWarn = listOf(
        "dev.xdark.feder.**",
        "gg.cristalix.enginex.render.util.GLUtils",
        "jakarta.**"
    )
}

dependencies {
    implementation(project(":commons"))
    implementation(project(":client-commons"))
    implementation(rootProject.libs.simulator.mod)
    implementation(rootProject.libs.simulator.pet.mod)
    implementation(rootProject.libs.simulator.aura.mod)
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
        dependsOn(":commons:jar", ":client-commons:jar")
        dependsOn("bundle")
        bundle.get()
    }

    jar {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
}

