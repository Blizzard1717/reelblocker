import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Versionsnummern kommen aus dem CI (-PversionCode=… -PversionName=…).
// versionCode steigt mit jedem Build, damit Updates sich über die alte Version installieren lassen.
val rbVersionCode = (findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
val rbVersionName = (findProperty("versionName") as String?) ?: (findProperty("rbVersion") as String? ?: "0.0.0")

// Signierdaten kommen ausschließlich aus Umgebungsvariablen (im CI aus GitHub Secrets).
// Der Keystore liegt nie im Repository.
val keystorePath: String? = System.getenv("RB_KEYSTORE_FILE")
val keystorePassword: String? = System.getenv("RB_KEYSTORE_PASSWORD")
val keyAliasName: String? = System.getenv("RB_KEY_ALIAS")
val hasSigning = !keystorePath.isNullOrBlank() && !keystorePassword.isNullOrBlank() && !keyAliasName.isNullOrBlank()

android {
    namespace = "de.reelblocker"
    compileSdk = 36

    defaultConfig {
        applicationId = "de.reelblocker.app"
        minSdk = 26
        targetSdk = 36
        versionCode = rbVersionCode
        versionName = rbVersionName
    }

    signingConfigs {
        if (hasSigning) {
            create("release") {
                storeFile = file(keystorePath!!)
                storePassword = keystorePassword
                keyAlias = keyAliasName
                keyPassword = keystorePassword
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    lint {
        // Ein Lint-Hinweis soll nie die APK-Auslieferung blockieren.
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core:1.16.0")
    testImplementation("junit:junit:4.13.2")
}
