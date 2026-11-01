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

    annotateSerializedNames = true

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

    annotateSerializedNames = true

    keepFieldNames = false

    proguardRules {
        raw("""
        -keepclassmembers,allowobfuscation class * {
            @com.google.gson.annotations.SerializedName <fields>;
        }
    """.trimIndent())
    }

    repackage = "m"

    keepAttributes = listOf(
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
        dependsOn(":commons:jar")
        dependsOn("bundle")
        bundle.get()
    }

    jar {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
}


val localCompression = file("compression.local.gradle")
if (localCompression.isFile) {
    apply(from = localCompression)
}
