plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.bletool"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.bletool"
        minSdk = 23
        targetSdk = 34
        // Versão: x.0.0 (impactante) / 0.x.0 (média) / 0.0.x (mini correção)
        // Valores estáticos para o F-Droid extrair via regex.
        // O CI pode sobrescrever com -PversionName=... -PversionCode=...
        versionCode = 101
        versionName = "0.1.1"
    }

    buildFeatures {
        viewBinding = true
    }

    signingConfigs {
        create("release") {
            // As credenciais vêm de variáveis de ambiente (definidas no CI).
            // Localmente, defina-as em local.properties ou gradle.properties (não commitar).
            storeFile = System.getenv("KEYSTORE_FILE")?.let { file(it) }
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS") ?: "bletool"
            keyPassword = System.getenv("KEY_PASSWORD") ?: System.getenv("KEYSTORE_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val signing = signingConfigs.getByName("release")
            if (signing.storeFile != null) {
                signingConfig = signing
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
