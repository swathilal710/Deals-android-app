import java.util.Properties

// MAPS_API_KEY lives in local.properties (git-ignored) so the key never reaches GitHub
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    id("com.google.devtools.ksp")  //plug-in for Room database
    alias(libs.plugins.dagger.hilt)
}

android {
    namespace = "com.scampy_hippos.deals"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.scampy_hippos.deals"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Filled into AndroidManifest.xml. Without a key the app still builds; maps just show blank.
        manifestPlaceholders["MAPS_API_KEY"] = localProperties.getProperty("MAPS_API_KEY", "")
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
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }
}

dependencies {
    // 1. Core Jetpack Compose & UI
    implementation(platform("androidx.compose:compose-bom:2026.08.00"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.runtime.livedata)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.constraintlayout)

    // 2. Android Core & Lifecycle Extensions
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coil.compose)

    // 3. Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // 4. Security & Encryption
    implementation(libs.androidx.security.crypto)
    implementation(libs.bcrypt)
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    implementation("com.google.crypto.tink:tink-android:1.15.0")
    implementation("at.favre.lib:bcrypt:0.10.2")

    // 5. Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)  // This handles your location database now!
    implementation(libs.firebase.storage)
    implementation(libs.firebase.functions)  // Username login / reset run on the server so emails stay private

    // 6. Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Glide for products
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // For splash screen
    implementation("androidx.core:core-splashscreen:1.0.1")

    // For location features
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.google.maps.android:maps-compose:6.2.1")
    implementation("com.google.accompanist:accompanist-permissions:0.34.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")

    //For notifications
    implementation(platform("com.google.firebase:firebase-bom:33.1.0")) // Use the latest BOM version
    implementation("com.google.firebase:firebase-messaging")

    // Retrofit for API calls
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    // Gson Converter to parse JSON responses
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // 7. Dependency Injection (Hilt) 👈 Add these lines here
    implementation(libs.dagger.hilt.android)
    ksp(libs.dagger.hilt.compiler)
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
}


