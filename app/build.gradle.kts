plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.androidx.baselineprofile)
}

// Schema JSON per version, committed: needed to write and test migrations later.
room {
    schemaDirectory("$projectDir/schemas")
}

// Profiles are generated on demand (:app:generateBaselineProfile) and committed, not on every build.
baselineProfile {
    automaticGenerationDuringBuild = false
    // Also lay out the dex so startup code sits together (uses the startup profile).
    dexLayoutOptimization = true
}

android {
    namespace = "com.cuppie.cupfin"
    // Compose BOM 2026.12 needs Android 37.1+ to compile against.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.cuppie.cupfin"
        minSdk = 26
        targetSdk = 37
        versionCode = 10
        versionName = "0.6.1"
    }

    buildTypes {
        release {
            // Judge animation smoothness only on this build type: debug Compose is much slower.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Local testing only; replace with a real release key before publishing.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

androidComponents {
    onVariants { variant ->
        // Demo history on first launch everywhere except the real release build: debug for working on
        // the screens, the benchmark variants so profiles and measurements cover screens full of data.
        variant.buildConfigFields?.put(
            "DEMO_DATA",
            com.android.build.api.variant.BuildConfigField("boolean", (variant.buildType != "release").toString(), "Seed demo data"),
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))
    implementation(libs.androidx.room.runtime)
    // Google Drive backup: sign-in and the Drive permission only; the Drive API itself is plain HTTPS.
    implementation(libs.play.services.auth)
    // Home-screen widgets (HANDOFF В§8.7). Glance runs on WorkManager, which starts on demand (CupFinApp).
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.work.runtime)
    ksp(libs.androidx.room.compiler)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
