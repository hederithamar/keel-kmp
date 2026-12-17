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
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
