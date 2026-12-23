plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.sachachtrl.droidpilot.report"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig { minSdk = 31 }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// The same file is read by the tests of the MCP server.
tasks.withType<Test>().configureEach {
    inputs.dir(rootProject.file("../tests/fixtures")).withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    api(project(":core"))
    api(project(":collectors:apps"))
    api(project(":collectors:battery"))
    api(project(":collectors:device"))
    api(project(":collectors:network"))
    api(project(":collectors:security"))
    api(project(":integrations:shizuku"))
    implementation(libs.coroutines.core)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
}
