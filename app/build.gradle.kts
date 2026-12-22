import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localKeystoreProps = Properties()
val localKeystoreFile = rootProject.file("keystore.properties")
if (localKeystoreFile.exists()) {
    localKeystoreFile.inputStream().use { localKeystoreProps.load(it) }
}

val envKeystorePath: String? = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
val propKeystorePath: String? = localKeystoreProps.getProperty("storeFile")?.takeIf { it.isNotBlank() }
val resolvedKeystorePath: String? = envKeystorePath ?: propKeystorePath
val hasReleaseSigning = resolvedKeystorePath != null &&
    file(resolvedKeystorePath).exists() &&
    !(System.getenv("KEYSTORE_PASSWORD") ?: localKeystoreProps.getProperty("storePassword")).isNullOrBlank() &&
    !(System.getenv("KEY_ALIAS") ?: localKeystoreProps.getProperty("keyAlias")).isNullOrBlank() &&
    !(System.getenv("KEY_PASSWORD") ?: localKeystoreProps.getProperty("keyPassword")).isNullOrBlank()

android {
    namespace = "com.antigravity.chinesechange"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.antigravity.chinesechange"
        minSdk = 29
        targetSdk = 35
        versionCode = 10000
        versionName = "1.0.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(resolvedKeystorePath!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                    ?: localKeystoreProps.getProperty("storePassword")
                keyAlias = System.getenv("KEY_ALIAS")
                    ?: localKeystoreProps.getProperty("keyAlias")
                keyPassword = System.getenv("KEY_PASSWORD")
                    ?: localKeystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
