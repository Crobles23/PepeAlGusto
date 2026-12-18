// Activa Android, Compose y la generación de código de Room con KSP.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Configura el paquete y la versión del SDK usada para compilar.
android {
    namespace = "com.example.pepe_al_gusto"
    compileSdk {
        version = release(37)
    }

    // Define la compatibilidad mínima, la versión de la app y el ejecutor de pruebas.
    defaultConfig {
        applicationId = "com.example.pepe_al_gusto"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Mantiene desactivada la optimización para la compilación release.
    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    // Usa compatibilidad de código Java 11.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // Desactiva animaciones durante las pruebas de interfaz.
    testOptions {
        animationsDisabled = true
    }
    // Habilita Jetpack Compose para construir las pantallas.
    buildFeatures {
        compose = true
    }
}

// Exporta el esquema de Room a la carpeta schemas del módulo.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Incluye Room, ViewModel, navegación, carga de imágenes y las librerías de Compose.
dependencies {
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.coil.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Añade herramientas para pruebas locales, pruebas Android y depuración.
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}