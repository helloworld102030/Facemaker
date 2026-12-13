plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.kai.facemaker"
    compileSdk = 36

    defaultConfig {
        // Must be identical to the phone module so the Data Layer connects them.
        applicationId = "com.kai.facemaker"
        minSdk = 36
        targetSdk = 36
        versionCode = 2
        versionName = "2.0"
    }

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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.wear.watchfacepush:watchfacepush:1.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
    implementation("androidx.work:work-runtime-ktx:2.10.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
}
