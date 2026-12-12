plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.kai.facemaker"
    compileSdk = 35

    defaultConfig {
        // Must be identical to the watch module so the Data Layer connects them.
        applicationId = "com.kai.facemaker"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Both APKs are signed with the same key (also required by the Data Layer).
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("facemaker.jks")
            storePassword = "facemaker"
            keyAlias = "facemaker"
            keyPassword = "facemaker"
        }
    }

    sourceSets {
        getByName("main") {
            java.srcDir("../shared/src/main/kotlin")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
}
