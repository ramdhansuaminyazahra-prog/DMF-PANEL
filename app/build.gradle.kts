import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.dancemusick.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dancemusick.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // API key dibaca dari gradle.properties (youtube.api.key)
        // dan juga bisa diganti dari dalam aplikasi (Settings).
        val secretsFile = rootProject.file("secrets.properties")
        val secretProperties = Properties().apply {
            if (secretsFile.exists()) {
                secretsFile.inputStream().use { input -> this.load(input) }
            }
        }
        val ytKey = providers.gradleProperty("youtube.api.key")
            .orElse(providers.environmentVariable("YOUTUBE_API_KEY"))
            .getOrElse("")
            .ifBlank { secretProperties.getProperty("youtube.api.key").orEmpty() }
            .trim()
        val escapedYtKey = ytKey.replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "YOUTUBE_API_KEY", "\"$escapedYtKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // Core AndroidX
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Jetpack Compose (BOM)
    implementation(platform("androidx.compose:compose-bom:2025.01.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Networking — YouTube Data API v3
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.google.code.gson:gson:2.11.0")

    // Image loading (thumbnail YouTube)
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Simpan API key + lagu favorit secara lokal
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    testImplementation("junit:junit:4.13.2")
}
