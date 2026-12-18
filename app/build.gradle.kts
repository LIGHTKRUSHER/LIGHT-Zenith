plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.lightkrusher.zenith"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lightkrusher.zenith"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("debug") {
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
        create("release") {
            // In CI, keystore is auto-generated. See .github/workflows/release.yml
            val storeFile = project.file(project.findProperty("RELEASE_KEYSTORE")?.toString() ?: "${project.buildDir}/release-keystore.jks")
            storePassword = project.findProperty("RELEASE_KEYSTORE_PASSWORD")?.toString() ?: "zenith_release"
            keyAlias = project.findProperty("RELEASE_KEY_ALIAS")?.toString() ?: "zenith"
            keyPassword = project.findProperty("RELEASE_KEY_PASSWORD")?.toString() ?: "zenith_release"
            if (storeFile.exists()) {
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            if (project.file("${project.buildDir}/release-keystore.jks").exists() ||
                project.findProperty("RELEASE_KEYSTORE") != null
            ) {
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
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
}
