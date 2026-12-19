plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.lightkrusher.zenith"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lightkrusher.zenith"
        minSdk = 24
        targetSdk = 35
        versionCode = 9
        versionName = "2.6.0"
    }

    val releaseKeystoreFile = project.findProperty("RELEASE_KEYSTORE")
        ?.toString()
        ?.let { project.file(it) }
        ?.takeIf { it.exists() }

    signingConfigs {
        if (releaseKeystoreFile != null) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = project.findProperty("RELEASE_KEYSTORE_PASSWORD")?.toString() ?: ""
                keyAlias = project.findProperty("RELEASE_KEY_ALIAS")?.toString() ?: ""
                keyPassword = project.findProperty("RELEASE_KEY_PASSWORD")?.toString() ?: ""
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            // Uses the default Android debug keystore (~/.android/debug.keystore)
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            if (releaseKeystoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
}
