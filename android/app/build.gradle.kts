plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.qrsentinel.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.qrsentinel.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // Cámara
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // Lector de QR (modelo incluido en la app, funciona sin internet)
    implementation(libs.mlkit.barcode)

    // Modelo BiLSTM (.tflite)
    implementation(libs.litert)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
