plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

// Production mobile API config comes from a Gradle property or environment
// variable at build time (-PmobileApiKey=... / MOBILE_API_KEY, likewise
// mobileBaseUrl / MOBILE_BASE_URL) so the real key is never committed.
// Without them, internal/release fall back to the staging defaults below
// (CI prints a warning) and dev builds keep working unchanged.
fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val prodMobileApiKey: String? =
    (findProperty("mobileApiKey") as String? ?: System.getenv("MOBILE_API_KEY"))
        ?.trim()?.takeIf { it.isNotEmpty() }
val prodMobileBaseUrl: String =
    (findProperty("mobileBaseUrl") as String? ?: System.getenv("MOBILE_BASE_URL"))
        ?.trim()?.takeIf { it.isNotEmpty() }
        // Neutral reserved host: /api/* is never host-guarded on it and the
        // tenant is resolved from the login identifier, not the subdomain.
        ?: "https://api.qawmierp.shop/api/mobile/"

android {
    namespace = "com.qawmierp.apk"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.qawmierp.apk"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Staging default (director-approved resume 2026-12-16); switch to
        // production URL before any pilot/release build.
        buildConfigField("String", "DEFAULT_BASE_URL", "\"https://qawmierp-staging.netlify.app/api/mobile/\"")
        buildConfigField("String", "MOBILE_API_KEY", "\"dev-mobile-api-key\"")
    }

    buildTypes {
        release {
            if (prodMobileApiKey != null) {
                buildConfigField("String", "DEFAULT_BASE_URL", buildConfigString(prodMobileBaseUrl))
                buildConfigField("String", "MOBILE_API_KEY", buildConfigString(prodMobileApiKey))
            } else {
                logger.warn("MOBILE_API_KEY not provided: release build uses STAGING mobile API defaults")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
        // Batch 27 B1: release-mode build for on-device verification —
        // minified + shrunk, not debuggable (so HttpLogging BODY stays off,
        // see NetworkModule), signed with the debug key so it installs over
        // the debug APK. Release signing is untouched.
        create("internal") {
            initWith(getByName("release"))
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            if (prodMobileApiKey != null) {
                buildConfigField("String", "DEFAULT_BASE_URL", buildConfigString(prodMobileBaseUrl))
                buildConfigField("String", "MOBILE_API_KEY", buildConfigString(prodMobileApiKey))
            } else {
                logger.warn("MOBILE_API_KEY not provided: internal build uses STAGING mobile API defaults")
            }
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    androidResources {
        noCompress += "tflite"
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

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // Hilt DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Network & Serialization
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)

    // Storage & Offline Sync
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.security.crypto)
    implementation(libs.work.runtime.ktx)

    // Firebase Cloud Messaging (Batch B push)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging.ktx)

    // Media & Coroutines
    implementation(libs.coil.compose)
    // QR codes for official ID card / certificate verification + scan hajira
    implementation(libs.zxing.core)
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    // On-device face detection + landmarks (bundled model, fully offline)
    implementation(libs.mlkit.face.detection)
    // On-device MobileFaceNet embedding (bundled .tflite, fully offline)
    implementation(libs.litert)
    implementation(libs.androidx.exifinterface)
    implementation(libs.kotlinx.coroutines.android)

    // Unit Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)

    debugImplementation(libs.androidx.ui.tooling)
}
