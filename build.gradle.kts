// APP MODULE build file. Do not put plugin versions in this file.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.unirc.gimbalbridge"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.unirc.gimbalbridge"
        minSdk = 26
        targetSdk = 32
        versionCode = 2
        versionName = "0.2.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
