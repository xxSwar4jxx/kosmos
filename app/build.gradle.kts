plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val arkaKeystorePath = System.getenv("ARKA_KEYSTORE_FILE")
val arkaStorePassword = System.getenv("ARKA_KEYSTORE_PASSWORD")
val arkaKeyAlias = System.getenv("ARKA_KEY_ALIAS")
val arkaKeyPassword = System.getenv("ARKA_KEY_PASSWORD")
val hasPersistentSigning = listOf(
    arkaKeystorePath,
    arkaStorePassword,
    arkaKeyAlias,
    arkaKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "space.swar4j.kosmos"
    compileSdk = 36

    signingConfigs {
        if (hasPersistentSigning) {
            create("persistentDebug") {
                storeFile = file(arkaKeystorePath!!)
                storePassword = arkaStorePassword
                keyAlias = arkaKeyAlias
                keyPassword = arkaKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (hasPersistentSigning) {
                signingConfig = signingConfigs.getByName("persistentDebug")
            }
        }
    }

    defaultConfig {
        applicationId = "space.swar4j.kosmos"
        minSdk = 26
        targetSdk = 36
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 13
        versionName = "0.9.4"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.12.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    // FFmpeg build supplies a software decode path when device MediaCodec fails.
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.9")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
