import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// CI sets GITHUB_RUN_NUMBER. The run number is the versionCode, so every
// build on main is newer than the last one (needed for in-app updates).
val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toIntOrNull() ?: 1

// The OAuth client secret must not be committed. CI sends it as the
// GOOGLE_CLIENT_SECRET secret; a local build can put google.client.secret in
// local.properties (gitignored).
val googleClientSecret: String = run {
    val fromEnv = System.getenv("GOOGLE_CLIENT_SECRET")
    if (!fromEnv.isNullOrBlank()) fromEnv.trim()
    else {
        val file = rootProject.file("local.properties")
        if (file.exists()) {
            Properties().apply { file.inputStream().use { load(it) } }
                .getProperty("google.client.secret")
                .orEmpty()
                .trim()
        } else ""
    }
}

android {
    namespace = "tcuongdz.neko.record"
    compileSdk = 35

    defaultConfig {
        applicationId = "tcuongdz.neko.record"
        minSdk = 26
        targetSdk = 34
        versionCode = buildNumber
        versionName = "1.$buildNumber"
        buildConfigField("String", "GOOGLE_CLIENT_SECRET", "\"$googleClientSecret\"")
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("release") {
            // Same key for every CI build, so an in-app update can replace the app.
            storeFile = rootProject.file("keystore/neko-release.p12")
            storePassword = "nekorecord"
            keyAlias = "neko"
            keyPassword = "nekorecord"
            storeType = "PKCS12"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Screen capture + RTMP encoder
    implementation("com.github.pedroSG94.RootEncoder:library:2.8.2")

    // Burn the logo into the finished MP4 (Transformer + overlay effect)
    implementation("androidx.media3:media3-transformer:1.5.1")
    implementation("androidx.media3:media3-effect:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")

    // Offline text recognition for the "screen text" end detection
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // Shizuku (reboot without root)
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
