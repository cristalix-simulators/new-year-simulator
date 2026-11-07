java {
    targetCompatibility = JavaVersion.VERSION_1_8
    sourceCompatibility = JavaVersion.VERSION_1_8
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

dependencies {
    implementation(libs.simulator.commons)
    compileOnly("com.google.code.gson:gson:2.14.0")
    compileOnly(libs.jakarta.validation)
}
