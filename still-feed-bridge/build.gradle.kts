plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.stilllauncher.feedbridge"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.stilllauncher.feedbridge"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Signed with the exact same keystore as Still Launcher (:app) so the
  // signature-level permission BIND_FEED_BRIDGE grants exclusive access.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      // Required so Google App permits WINDOW_OVERLAY binding from a non-system bridge APK.
      isDebuggable = true
      isCrunchPngs = false
      isMinifyEnabled = false
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      isDebuggable = true
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
    aidl = true
    buildConfig = true
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
    }
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)

  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
}

tasks.register("syncCompanionApks") {
  dependsOn("assembleDebug", ":app:assembleDebug")
  val bridgeApkProvider = layout.buildDirectory.file("outputs/apk/debug/still-feed-bridge-debug.apk")
  val rootBridgeApk = rootProject.layout.projectDirectory.file("still-feed-bridge.apk").asFile
  val rootAppApk = rootProject.layout.projectDirectory.file("app-debug.apk").asFile
  val outDir = rootProject.layout.projectDirectory.dir(".build-outputs").asFile
  val appDebugApk = rootProject.layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk").asFile
  doLast {
    val bridgeApk = bridgeApkProvider.get().asFile
    if (bridgeApk.exists()) {
      bridgeApk.copyTo(rootBridgeApk, overwrite = true)
      outDir.mkdirs()
      bridgeApk.copyTo(File(outDir, "still-feed-bridge.apk"), overwrite = true)
    }
    if (appDebugApk.exists()) {
      appDebugApk.copyTo(rootAppApk, overwrite = true)
      outDir.mkdirs()
      appDebugApk.copyTo(File(outDir, "app-debug.apk"), overwrite = true)
    }
  }
}
