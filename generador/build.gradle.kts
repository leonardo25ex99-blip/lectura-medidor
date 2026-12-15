plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.leonardo.medidorluz.generador"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.leonardo.medidorluz.generador"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Firma fija opcional (secretos FIRMA_KEYSTORE_B64 y FIRMA_CLAVE en GitHub):
    // así las actualizaciones se instalan encima y la activación no se pierde.
    val firma = rootProject.file("firma/medidor.jks")
    val claveFirma = System.getenv("FIRMA_CLAVE") ?: ""
    if (firma.exists() && claveFirma.isNotEmpty()) {
        signingConfigs {
            create("fija") {
                storeFile = firma
                storePassword = claveFirma
                keyAlias = "medidor"
                keyPassword = claveFirma
            }
        }
    }

    sourceSets {
        getByName("main") { java.srcDir("../shared/licencia") }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("fija")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = false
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
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
}
