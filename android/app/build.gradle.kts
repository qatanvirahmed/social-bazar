plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

val useEmulatorProp: Boolean = (project.findProperty("useEmulator") as? String)?.toBoolean() ?: false

android {
    namespace = "com.socialbazar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.socialbazar.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0-mvp"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Default to LIVE Firebase (social-bazar-d2971) so debug APKs work on real phones.
        // Pass -PuseEmulator=true to Gradle when testing against a local Emulator Suite.
        buildConfigField("boolean", "USE_FIREBASE_EMULATOR", useEmulatorProp.toString())
        buildConfigField("String", "EMULATOR_HOST", "\"10.0.2.2\"")
        buildConfigField("int", "AUTH_EMULATOR_PORT", "9099")
        buildConfigField("int", "FIRESTORE_EMULATOR_PORT", "8080")
        buildConfigField("int", "STORAGE_EMULATOR_PORT", "9199")
        buildConfigField("int", "FUNCTIONS_EMULATOR_PORT", "5001")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("boolean", "USE_FIREBASE_EMULATOR", "false")
        }
        debug {
            isMinifyEnabled = false
            buildConfigField("boolean", "USE_FIREBASE_EMULATOR", useEmulatorProp.toString())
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

    androidResources {
        generateLocaleConfig = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose & Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)

    // Paging 3
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)

    // Image loading & EXIF stripping
    implementation(libs.coil.compose)
    implementation(libs.androidx.exifinterface)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Firebase (BOM)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth.ktx)
    implementation(libs.firebase.firestore.ktx)
    implementation(libs.firebase.storage.ktx)
    implementation(libs.firebase.functions.ktx)
    implementation(libs.firebase.messaging.ktx)

    // Google Sign-In, Facebook Login (email + public_profile only), AdMob
    implementation(libs.play.services.auth)
    implementation(libs.facebook.login)
    implementation(libs.play.services.ads)
}
