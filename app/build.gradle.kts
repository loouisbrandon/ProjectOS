plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.margantcovka.tvlauncher"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.margantcovka.tvlauncher.projectos"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "0.8.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Пока подписываем debug-ключом, чтобы release ставился на телевизор без своего keystore.
            signingConfig = signingConfigs.getByName("debug")
        }
        create("cinema") {
            initWith(getByName("release"))
            applicationIdSuffix = ".cinema"
            versionNameSuffix = "-experimental"
            matchingFallbacks += "release"
        }
    }

    // Apenas o experimento fica fora da lista de candidatos ao HOME.
    sourceSets.getByName("debug").manifest.srcFile("src/release/AndroidManifest.xml")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
