import java.io.File
plugins {
    alias(libs.plugins.android.app)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    id("kotlin-parcelize")
}

android {
    namespace = "com.soundimitate"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.soundimitate.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Release APK for public distribution. Defaults to the standard debug
        // keystore on this machine; for production releases point
        // -PreleaseKeystore at your own keystore.
        create("release") {
            val storeFilePath =
                (project.findProperty("releaseKeystore") as String?)
                    ?: System.getProperty("user.home") + "/.android/debug.keystore"
            storeFile = File(storeFilePath)
            storePassword = (project.findProperty("releaseKeystorePassword") as String?) ?: "android"
            keyAlias = (project.findProperty("releaseKeyAlias") as String?) ?: "androiddebugkey"
            keyPassword = (project.findProperty("releaseKeyPassword") as String?) ?: "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = false
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Core modules
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:viewmodel"))
    implementation(project(":core:ui"))
    implementation(project(":core:local"))
    
    // Features module
    implementation(project(":features"))
    
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.compose.tooling)
    implementation(libs.activity)
    implementation(libs.lifecycle)
    implementation(libs.viewmodel)
    implementation(libs.navigation)
    implementation(libs.coroutines)
    implementation(libs.serialization)
    implementation(libs.okhttp)
    
    // Room Database
    
    // Media3 ExoPlayer
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    
    androidTestImplementation("androidx.test.ext:junit:1.2.0")
    androidTestImplementation(libs.compose.test)
    debugImplementation(libs.compose.tooling)
}

