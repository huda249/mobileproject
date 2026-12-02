import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Read the local.properties file to access the Maps API key.
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")

if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use {
        localProperties.load(it)
    }
}

android {
    namespace = "com.example.photoapp"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.photoapp"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Pass the Google Maps API key to AndroidManifest.xml.
        // This keeps the actual key out of the GitHub source code.
        manifestPlaceholders["MAPS_API_KEY"] =
            localProperties.getProperty("MAPS_API_KEY", "")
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
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    // Retrieves the device's current GPS location.
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Displays Google Maps and saved memory markers.
    implementation("com.google.android.gms:play-services-maps:19.2.0")

    // Displays saved memories in a scrollable list.
    implementation("androidx.recyclerview:recyclerview:1.4.0")

    // Testing dependencies.
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}