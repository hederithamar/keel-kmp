plugins {
    alias(libs.plugins.keel.kmp.library)
    alias(libs.plugins.sqldelight)
}

/**
 * Optional (extras/README.md). Local database with SQLDelight: each platform's connection, the migrations
 * verified by the build and an example table with the "what is saved is the source; the server brings it up to
 * date" pattern. How to add tables and migrations: this module's README.md.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            api(libs.sqldelight.runtime)
            api(libs.sqldelight.coroutines)
            implementation(libs.sqldelight.async)
        }
        matching { it.name == "androidMain" }.configureEach {
            dependencies {
                implementation(libs.sqldelight.driver.android)
                // To pick up the app context at startup, without the project having to pass it.
                implementation(libs.androidx.startup)
            }
        }
        matching { it.name == "iosMain" }.configureEach { dependencies { implementation(libs.sqldelight.driver.native) } }
        matching { it.name == "jvmMain" }.configureEach { dependencies { implementation(libs.sqldelight.driver.jvm) } }
        matching { it.name == "wasmJsMain" }.configureEach {
            dependencies {
                implementation(libs.sqldelight.driver.web)
                implementation(libs.kotlinx.browser)
                // SQLite compiled for the browser and the worker that runs it off the page thread.
                implementation(npm("@cashapp/sqldelight-sqljs-worker", libs.versions.sqldelight.get()))
                implementation(npm("sql.js", "1.13.0"))
                implementation(devNpm("copy-webpack-plugin", "12.0.2"))
            }
        }
        matching { it.name == "jvmTest" }.configureEach {
            dependencies {
                implementation(libs.sqldelight.driver.jvm)
                implementation(projects.foundation.testing)
            }
        }
    }
}

sqldelight {
    databases {
        create("KeelDatabase") {
            packageName.set("dev.keel.extras.database.db")
            // Queries are `suspend` on every platform: on web there is no other way, and this way the code is one.
            generateAsync.set(true)
            // The schema of each version is saved (1.db, 2.db…): with them the build checks that the
            // migrations lead from each previous version to today's.
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}
