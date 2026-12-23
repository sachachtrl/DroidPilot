plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.sachachtrl.droidpilot.collectors.security"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig { minSdk = 31 }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core"))
    implementation(libs.coroutines.core)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
}
