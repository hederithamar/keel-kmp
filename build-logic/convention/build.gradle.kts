plugins {
    `kotlin-dsl`
}

group = "dev.keel.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.compose.compiler.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "keel.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "keel.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("featureApi") {
            id = "keel.feature.api"
            implementationClass = "FeatureApiConventionPlugin"
        }
        register("featureImpl") {
            id = "keel.feature.impl"
            implementationClass = "FeatureImplConventionPlugin"
        }
        register("androidApplication") {
            id = "keel.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
    }
}
