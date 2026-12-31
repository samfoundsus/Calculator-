import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
}

fun readPropOrEnv(name: String): String? =
  (project.findProperty(name) as? String)?.trim()?.takeIf { it.isNotEmpty() }
    ?: System.getenv(name)?.trim()?.takeIf { it.isNotEmpty() }

val resolvedVersionName: String =
  readPropOrEnv("appVersionName")?.removePrefix("v")
    ?: "0.1.0"

val resolvedVersionCode: Int =
  readPropOrEnv("appVersionCode")?.toIntOrNull()
    ?: 1

val resolvedGithubRepo: String =
  (project.findProperty("githubRepo") as? String)?.trim()
    ?: System.getenv("GITHUB_REPO")?.trim()
    ?: ""

val resolvedBuildDate: String =
  readPropOrEnv("buildDate")
    ?: LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.ISO_LOCAL_DATE)

fun escapeForBuildConfigString(value: String): String =
  value.replace("\\", "\\\\").replace("\"", "\\\"")

android {
  namespace = "com.example"
  compileSdk = 37

  defaultConfig {
    applicationId = "com.samfoundsus.calculator"
    minSdk = 26
    targetSdk = 36
    versionCode = resolvedVersionCode
    versionName = resolvedVersionName

    buildConfigField("String", "GITHUB_REPO", "\"${escapeForBuildConfigString(resolvedGithubRepo)}\"")
    buildConfigField("String", "BUILD_DATE", "\"${escapeForBuildConfigString(resolvedBuildDate)}\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    ndk {
      abiFilters += listOf("arm64-v8a", "armeabi-v7a")
    }
  }

  androidResources {
    localeFilters += listOf("en")
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
    val relKeystorePath = readPropOrEnv("KEYSTORE_PATH")
    val relKeystorePassword = readPropOrEnv("KEYSTORE_PASSWORD")
    val relKeyAlias = readPropOrEnv("KEY_ALIAS")
    val relKeyPassword = readPropOrEnv("KEY_PASSWORD")
    val hasReleaseSigning =
      relKeystorePath != null &&
        relKeystorePassword != null &&
        relKeyAlias != null &&
        relKeyPassword != null &&
        file(relKeystorePath).exists()
    create("release") {
      if (hasReleaseSigning) {
        storeFile = file(relKeystorePath!!)
        storePassword = relKeystorePassword
        keyAlias = relKeyAlias
        keyPassword = relKeyPassword
      } else {
        storeFile = file("${rootDir}/debug.keystore")
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = true
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  packaging {
    jniLibs {
      useLegacyPackaging = false
    }
    resources {
      excludes += listOf(
        "/META-INF/{AL2.0,LGPL2.1}",
        "/META-INF/LICENSE*",
        "/META-INF/NOTICE*",
        "/META-INF/DEPENDENCIES",
        "/META-INF/INDEX.LIST",
        "/META-INF/*.kotlin_module",
        "/META-INF/*.version",
        "DebugProbesKt.bin",
        "kotlin-tooling-metadata.json",
        "kotlin/**"
      )
    }
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

// Unused dependencies are commented out below to keep APK size and build times minimal.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.text.google.fonts)
  // implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.glance.material3)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // implementation(libs.firebase.firestore)
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  // implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  // testImplementation(libs.androidx.compose.ui.test.junit4)
  // testImplementation(libs.androidx.core)
  // testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  // testImplementation(libs.robolectric)
  // androidTestImplementation(platform(libs.androidx.compose.bom))
  // androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  // androidTestImplementation(libs.androidx.espresso.core)
  // androidTestImplementation(libs.androidx.junit)
  // androidTestImplementation(libs.androidx.runner)
  // debugImplementation(libs.androidx.compose.ui.test.manifest)
  // debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
