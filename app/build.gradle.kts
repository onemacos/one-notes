plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.applenotes"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.example.applenotes"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.1.0-beta.1"
    }

    signingConfigs {
        // Stable project-owned keystore so every release-tagged build is
        // signed with the SAME key. Without this, GH Actions generates a
        // fresh ~/.android/debug.keystore per runner and users can't upgrade
        // across releases (Android rejects an APK update with a different
        // signing certificate).
        //
        // Password is committed alongside the keystore on purpose — this is
        // an alpha self-signed cert, not a Play Store key. Anyone who can
        // pull the repo can rebuild & sign their own APK; that's the
        // expected level of trust for a research project.
        create("releaseAlpha") {
            storeFile = file("keystore/release.keystore")
            storePassword = "notesoffruit"
            keyAlias = "notes-of-fruit"
            keyPassword = "notesoffruit"
        }
        // Private release key, supplied by CI from GitHub secrets
        // (NOTES_ONE_KEYSTORE_B64 → file, plus passwords). The committed
        // alpha key above is public, so anyone could sign a look-alike
        // update with it; real releases must use this one when available.
        val ksPath = System.getenv("NOTES_ONE_KEYSTORE_PATH")
        if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
            create("releasePrivate") {
                storeFile = file(ksPath)
                storePassword = System.getenv("NOTES_ONE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NOTES_ONE_KEY_ALIAS") ?: "notes-one"
                keyPassword = System.getenv("NOTES_ONE_KEY_PASSWORD")
                    ?: System.getenv("NOTES_ONE_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("releasePrivate")
                ?: signingConfigs.getByName("releaseAlpha")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
      compose = true
      aidl = false
      buildConfig = false
      shaders = false
    }

    packaging {
      resources {
        excludes += "/META-INF/{AL2.0,LGPL2.1}"
      }
    }

    testOptions {
      unitTests.isReturnDefaultValues = true
      unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)

  // HTTP + JSON + persistence
  implementation(libs.ktor.client.core)
  implementation(libs.ktor.client.okhttp)
  implementation(libs.ktor.client.logging)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.core.splashscreen)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  // End-to-end UI tests on the JVM: Robolectric + Compose test + a fake
  // iCloud behind Ktor's MockEngine (see app/src/test/.../e2e).
  testImplementation(composeBom)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.androidx.test.ext.junit)
  testImplementation(libs.ktor.client.mock)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}

// Full stack traces for failing unit tests in CI logs.
tasks.withType<Test>().configureEach {
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = false
    }
}

