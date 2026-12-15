plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Clave maestra de activación: viene del secreto ACTIVACION_SECRETO de GitHub (no está en el código).
// Se guarda enmascarada; la máscara debe coincidir con Licencia.kt.
val claveX: String = run {
    val clave = (System.getenv("ACTIVACION_SECRETO") ?: "").trim().toByteArray(Charsets.UTF_8)
    val mascara = intArrayOf(0x5A, 0xC3, 0x17, 0x9E, 0x64, 0x2B, 0xF1, 0x08)
    clave.mapIndexed { i, b -> "%02x".format((b.toInt() and 0xFF) xor mascara[i % mascara.size]) }.joinToString("")
}

android {
    namespace = "com.leonardo.medidorluz"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.leonardo.medidorluz"
        minSdk = 26
        targetSdk = 34
        versionCode = 6
        versionName = "1.5"
        buildConfigField("String", "CLAVE_X", "\"$claveX\"")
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
        buildConfig = true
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
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
