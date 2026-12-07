plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.rozklad.widget"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.rozklad.widget"
        minSdk = 26
        targetSdk = 34
        versionCode = 28
        versionName = "1.3"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("rozklad.p12")
            storeType = "PKCS12"
            storePassword = "rozklad123"
            keyAlias = "rozklad"
            keyPassword = "rozklad123"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    implementation("com.airbnb.android:lottie:6.4.0")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
}
