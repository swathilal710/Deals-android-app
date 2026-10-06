plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")  //plug-in for Room database
    id("com.google.gms.google-services") //plug-in for Firebase
}

android {
    namespace = "com.scampy_hippos.deals"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.scampy_hippos.deals"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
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
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }
}

dependencies {


    // 1. Core Jetpack Compose & UI (Handled perfectly by your Version Catalog)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3) // <-- This provides Surface & MaterialTheme!
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.constraintlayout)

    // 2. Android Core & Lifecycle Extensions
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.compose.runtime:runtime-livedata:1.7.5") // Fixed to modern stable version
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // 3. Database & Security Libraries
    implementation("at.favre.lib:bcrypt:0.10.2")
    implementation(libs.material)
    // For EncryptedSharedPreferences
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    val roomVersion = "2.6.1" // Changed to current stable Room version to avoid sync errors
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // 4. Firebase SDKs (Using Firebase BoM)
    implementation(platform("com.google.firebase:firebase-bom:33.5.0")) // Cleaned up to stable platform versionimplementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")

    // 5. Testing Libraries
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
}