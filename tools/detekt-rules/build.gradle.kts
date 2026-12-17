// Keel's own detekt rules (config/detekt/detekt.yml › keel). `./gradlew detekt` runs them.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.detekt.api)
    testImplementation(libs.detekt.api)
    // Since detekt 2.0.0-alpha.8 its API no longer brings the Kotlin compiler (detekt itself provides it when it runs
    // the rules); the tests load the rules' classes, which extend the compiler's PSI visitors.
    testRuntimeOnly("org.jetbrains.kotlin:kotlin-compiler:${libs.versions.kotlin.get()}")
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
