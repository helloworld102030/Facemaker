plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.kai.facemaker"
    compileSdk = 36

    defaultConfig {
        // Must be identical to the watch module so the Data Layer connects them.
        applicationId = "com.kai.facemaker"
        minSdk = 30
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 2
        versionName = "2.0"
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

// Build the binary manifest and resource table once, on the development machine.
// The phone only needs to replace two resources and sign the resulting APK.
val generatedAssets = layout.buildDirectory.dir("generated/faceAssets")
val sdkPath = android.sdkDirectory
val toolsPath = sdkPath.resolve("build-tools/" + android.buildToolsVersion)
val prepareFace by tasks.registering {
    val src = rootProject.file("face")
    val preview = rootProject.file("wear/src/main/res/drawable-nodpi/preview.png")
    inputs.dir(src)
    inputs.file(preview)
    outputs.dir(generatedAssets)
    doLast {
        val output = generatedAssets.get().asFile.apply { mkdirs() }
        val res = temporaryDir.resolve("res")
        src.resolve("res").copyRecursively(res, overwrite = true)
        preview.copyTo(res.resolve("drawable-nodpi/preview.png"), overwrite = true)
        val aapt = toolsPath.resolve(if (System.getProperty("os.name").startsWith("Windows")) "aapt2.exe" else "aapt2")
        val compiled = temporaryDir.resolve("compiled.zip")
        project.exec { commandLine(aapt, "compile", "--dir", res, "-o", compiled) }
        project.exec {
            commandLine(aapt, "link", "-I", sdkPath.resolve("platforms/android-36/android.jar"),
                "--manifest", src.resolve("AndroidManifest.xml"), "-o", output.resolve("base.zip"), compiled)
        }
    }
}
android.sourceSets["main"].assets.srcDir(generatedAssets)
tasks.named("preBuild").configure { dependsOn(prepareFace) }
tasks.withType<Test>().configureEach {
    dependsOn(prepareFace)
    systemProperty("face.base", generatedAssets.get().file("base.zip").asFile.absolutePath)
}
android.packaging.resources.excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/DEPENDENCIES")

// Guava already supplies ListenableFuture, including for AndroidX callers.
configurations.configureEach {
    exclude(group = "com.google.guava", module = "listenablefuture")
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.android.tools.build:apksig:9.2.1")
    // Google requires the latest published validator for each new design.
    implementation("com.google.android.wearable.watchface.validator:validator-push-android:1.1.0-alpha01")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("com.google.android.wearable.watchface.validator:validator-push:1.1.0-alpha01")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
}

configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "com.google.android.wearable.watchface.validator", module = "validator-push-android")
}
tasks.withType<Test>().configureEach {
    testLogging { showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
