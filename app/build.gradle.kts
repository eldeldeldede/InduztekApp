import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "cl.induztek.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.induztek.app"
        minSdk = 26 // java.time (LocalDate...) necesita API 26; RNF-08: celulares Android estándar
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val propiedades = Properties()
            val archivo = rootProject.file("keystore.properties")
            if (archivo.exists()) archivo.inputStream().use { propiedades.load(it) }
            storeFile = rootProject.file(propiedades.getProperty("storeFile", "keystore/induztek.jks"))
            storePassword = propiedades.getProperty("storePassword")
            keyAlias = propiedades.getProperty("keyAlias", "induztek")
            keyPassword = propiedades.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose) // viewModel() en Compose
    implementation(libs.androidx.lifecycle.runtime.compose)   // collectAsStateWithLifecycle()
    implementation(libs.androidx.navigation.compose)          // NavHost, composable(), navController
    implementation(libs.retrofit)                             // cliente HTTP hacia los microservicios
    implementation(libs.retrofit.converter.gson)              // JSON <-> clases Kotlin
    implementation(libs.okhttp)                               // motor HTTP (tiempos de espera)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}