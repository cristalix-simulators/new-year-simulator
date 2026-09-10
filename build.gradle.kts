import org.gradle.api.tasks.compile.JavaCompile

plugins {
    base
}

allprojects {
    group = "dev.jhonnik.newyear"
    version = "1.0.0-SNAPSHOT"

    repositories {
        mavenLocal()
        mavenCentral()

        maven {
            url = uri("https://repo.c7x.dev/repository/maven-public/")

            credentials {
                username = System.getenv("C7X_USERNAME")
                password = System.getenv("C7X_PASSWORD")
            }
        }
    }
}

subprojects {
    apply(plugin = "java")

    dependencies {
        add("compileOnly", rootProject.libs.lombok)
        add("annotationProcessor", rootProject.libs.lombok)
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.compilerArgs.add("-Xlint:unchecked")
        options.compilerArgs.add("-Xlint:deprecation")
    }
}