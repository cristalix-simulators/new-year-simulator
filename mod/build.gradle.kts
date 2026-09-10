plugins {
    alias(libs.plugins.cristalix.bundler)
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8

    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

dependencies {
    implementation(project(":commons"))

    implementation("dev.matswuuu.simulator:mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:pet-mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:aura-mod:1.0.0-SNAPSHOT")
}

bundle {
    modName = "NewYearSimulator"
    mainClass = "dev.jhonnik.newyear.NewYearSimulatorMod"
    author = "jhonnik"
    modVersion = project.version.toString()

    asyncModLoad = true
    obfuscate = true
    optimizationPasses = 10
}

tasks {
    jar {
        dependsOn(":commons:jar")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE

        exclude(
            "META-INF/*.SF",
            "META-INF/*.DSA",
            "META-INF/*.RSA"
        )

        val runtimeClasspathConfiguration =
            configurations.getByName("runtimeClasspath")

        from(
            runtimeClasspathConfiguration.map { dependency ->
                if (dependency.isDirectory) {
                    dependency
                } else {
                    zipTree(dependency)
                }
            }
        )
    }

    build {
        dependsOn(":commons:jar")
        dependsOn("bundle")
    }
}

afterEvaluate {
    tasks.named<gg.cristalix.bundler.BundlerTask>("bundle") {
        dontwarn("jakarta.**")
        dontnote("jakarta.**")

        keepclassmembernames(
            """
            class ** {
                <fields>;
            }
            """.trimIndent()
        )

        keepclassmembers(
            """
            class * {
                synthetic <methods>;
            }
            """.trimIndent()
        )

        keepclasseswithmembers(
            """
            class * {
                synthetic <methods>;
            }
            """.trimIndent()
        )
    }
}