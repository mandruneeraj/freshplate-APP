// Top-level Android application module configuration
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.freshplate"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.freshplate"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    // Keep big model files in assets uncompressed so they can be read quickly.
    androidResources {
        noCompress += listOf("pte", "model")
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // CameraX
    implementation("androidx.camera:camera-core:1.6.2")
    implementation("androidx.camera:camera-camera2:1.6.2")
    implementation("androidx.camera:camera-lifecycle:1.6.2")
    implementation("androidx.camera:camera-view:1.6.2")

    // ML Kit Barcode Scanning
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    // ML Kit on-device image labeling (food photo recognition)
    implementation("com.google.mlkit:image-labeling:17.0.9")

    // ML Kit Translate: lets the Llama chat work in about 60 languages offline (other languages use your AI key)
    implementation("com.google.mlkit:translate:17.0.3")

    // ExecuTorch runtime for running the Llama .pte on-device.
    // IMPORTANT: use the same version as the executorch Python package you exported the .pte with
    // (check with: pip show executorch). Browse versions on Maven Central: org.pytorch:executorch-android
    implementation("org.pytorch:executorch-android:1.0.0")

    // Real accounts: Firebase Authentication (e-mail, Google, Apple). Needs google-services.json, see SETUP-ACCOUNTS.txt
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    // Needed by the Firebase / Google sign-in screens (Theme.MaterialComponents)
    implementation("com.google.android.material:material:1.12.0")

    // Sign in with Google (Credential Manager)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Microsoft sign-in inside the app (MSAL, in-app login page, no browser)
    implementation("com.microsoft.identity.client:msal:8.+") {
        exclude(group = "com.microsoft.device.display", module = "display-mask")
    }
    implementation("androidx.appcompat:appcompat:1.7.0")

    // Coil for Image Loading
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Material Icons Extended
    implementation("androidx.compose.material:material-icons-extended")

    // Guava ListenableFuture for CameraX
    implementation("com.google.guava:guava:33.8.0-android")
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Switches Firebase on automatically once google-services.json is in this folder.
// The plugin itself is declared in the top-level build.gradle.kts (libs.plugins.google.services).
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}