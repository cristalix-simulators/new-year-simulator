import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.FieldVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

buildscript {
    repositories {
        mavenCentral()
    }

    dependencies {
        classpath("org.ow2.asm:asm:9.7")
    }
}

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

    // Temporary compatibility pin: tutorial:0.0.1 still targets the
    // AbstractButton#setEnabled bridge method removed in Enginex 5.17.1.
    implementation("gg.cristalix:enginex:5.17.0") {
        version {
            strictly("5.17.0")
        }
    }

    implementation("dev.matswuuu.simulator:mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:pet-mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:aura-mod:1.0.0-SNAPSHOT")
}

bundle {
    modName = "NewYearSimulator"
    mainClass = "dev.jhonnik.newyear.NewYearSimulatorMod"
    author = "jhonnik"

    asyncModLoad = true
    obfuscate = true
    optimizationPasses = 10

    modVersion = version.toString()
}

fun stripDebugAttributes(bytes: ByteArray): ByteArray {
    val reader = ClassReader(bytes)
    val writer = ClassWriter(reader, 0)

    reader.accept(object : ClassVisitor(Opcodes.ASM9, writer) {

        override fun visitSource(source: String?, debug: String?) = Unit

        override fun visitAnnotation(
            descriptor: String?,
            visible: Boolean
        ): AnnotationVisitor? = null

        override fun visitTypeAnnotation(
            typeRef: Int,
            typePath: org.objectweb.asm.TypePath?,
            descriptor: String?,
            visible: Boolean
        ): AnnotationVisitor? = null

        override fun visitField(
            access: Int,
            name: String?,
            descriptor: String?,
            signature: String?,
            value: Any?
        ): FieldVisitor {
            val delegate = super.visitField(
                access,
                name,
                descriptor,
                signature,
                value
            )

            return object : FieldVisitor(Opcodes.ASM9, delegate) {

                override fun visitAnnotation(
                    descriptor: String?,
                    visible: Boolean
                ): AnnotationVisitor? = null

                override fun visitTypeAnnotation(
                    typeRef: Int,
                    typePath: org.objectweb.asm.TypePath?,
                    descriptor: String?,
                    visible: Boolean
                ): AnnotationVisitor? = null
            }
        }

        override fun visitMethod(
            access: Int,
            name: String?,
            descriptor: String?,
            signature: String?,
            exceptions: Array<out String>?
        ): MethodVisitor {
            val delegate = super.visitMethod(
                access,
                name,
                descriptor,
                signature,
                exceptions
            )

            return object : MethodVisitor(Opcodes.ASM9, delegate) {

                override fun visitLineNumber(
                    line: Int,
                    start: org.objectweb.asm.Label
                ) = Unit

                override fun visitAnnotation(
                    descriptor: String?,
                    visible: Boolean
                ): AnnotationVisitor? = null

                override fun visitTypeAnnotation(
                    typeRef: Int,
                    typePath: org.objectweb.asm.TypePath?,
                    descriptor: String?,
                    visible: Boolean
                ): AnnotationVisitor? = null

                override fun visitParameterAnnotation(
                    parameter: Int,
                    descriptor: String?,
                    visible: Boolean
                ): AnnotationVisitor? = null

                override fun visitLocalVariable(
                    name: String?,
                    descriptor: String?,
                    signature: String?,
                    start: org.objectweb.asm.Label,
                    end: org.objectweb.asm.Label,
                    index: Int
                ) = Unit
            }
        }
    }, 0)

    return writer.toByteArray()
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

        val runtimeClasspath = configurations.getByName("runtimeClasspath")

        from(
            runtimeClasspath.map { dependency ->
                if (dependency.isDirectory) {
                    dependency
                } else {
                    zipTree(dependency)
                }
            }
        )
    }

    register("stripBundleDebugInfo") {
        dependsOn("bundle")

        val jarFile = layout.buildDirectory.file(
            "libs/${project.name}-bundle-${project.version}.jar"
        )

        inputs.file(jarFile)
        outputs.file(jarFile)

        doLast {
            val jar = jarFile.get().asFile
            val temporary = File.createTempFile(
                jar.nameWithoutExtension,
                ".jar",
                jar.parentFile
            )

            ZipInputStream(jar.inputStream().buffered()).use { input ->
                ZipOutputStream(temporary.outputStream().buffered()).use { output ->
                    var entry = input.nextEntry

                    while (entry != null) {
                        val bytes = input.readBytes()

                        val processed = if (entry.name.endsWith(".class")) {
                            stripDebugAttributes(bytes)
                        } else {
                            bytes
                        }

                        output.putNextEntry(
                            ZipEntry(entry.name).apply {
                                time = entry.time
                            }
                        )

                        output.write(processed)
                        output.closeEntry()
                        entry = input.nextEntry
                    }
                }
            }

            temporary.copyTo(jar, overwrite = true)
            temporary.delete()
        }
    }

    build {
        dependsOn("bundle", "stripBundleDebugInfo")
    }
}

afterEvaluate {
    tasks.named<gg.cristalix.bundler.BundlerTask>("bundle") {
        dontwarn("jakarta.**")
        dontnote("jakarta.**")

        doFirst {
            keepattributes(
                "!AnnotationDefault," +
                        "!RuntimeVisibleAnnotations," +
                        "!RuntimeInvisibleAnnotations," +
                        "!RuntimeVisibleParameterAnnotations," +
                        "!RuntimeInvisibleParameterAnnotations," +
                        "Signature,InnerClasses,EnclosingMethod"
            )
        }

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
