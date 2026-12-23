plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.sachachtrl.droidpilot.integrations.shizuku"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    buildFeatures { aidl = true }

    defaultConfig {
        minSdk = 31
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core"))
    implementation(libs.coroutines.core)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    testImplementation(libs.junit)
}
