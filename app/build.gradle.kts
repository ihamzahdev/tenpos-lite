import com.android.build.api.artifact.SingleArtifact
import org.gradle.api.tasks.Copy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.tenpos.lite"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.tenpos.lite"
    minSdk = 26 // Android 8.0, target HP lama RAM 2 GB
    targetSdk = 35 // Lebih konservatif untuk Android 8-14; compileSdk tetap 37 untuk library
    versionCode = 10
    versionName = "1.2.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Release ditandatangani hanya jika secret environment tersedia.
  // Simpan keystore dan password di GitHub Actions Secrets, bukan di repository.
  val releaseKeystore = System.getenv("KEYSTORE_PATH")
  val releaseStorePassword = System.getenv("STORE_PASSWORD")
  val releaseKeyAlias = System.getenv("KEY_ALIAS")
  val releaseKeyPassword = System.getenv("KEY_PASSWORD")
  val canSignRelease = !releaseKeystore.isNullOrBlank() &&
      !releaseStorePassword.isNullOrBlank() && !releaseKeyAlias.isNullOrBlank() &&
      !releaseKeyPassword.isNullOrBlank()
  // Workflow rilis mengirim -PrequireReleaseSigning=true agar build release
  // tidak pernah diam-diam menghasilkan APK unsigned.
  if (project.findProperty("requireReleaseSigning") == "true" && !canSignRelease) {
    throw GradleException("Signing release wajib tetapi secret KEYSTORE_PATH/STORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD belum lengkap.")
  }

  if (canSignRelease) {
    signingConfigs {
      create("release") {
        storeFile = file(releaseKeystore!!)
        storePassword = releaseStorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }
  buildTypes {
    release {
      // R8 + shrink resources: APK release jauh lebih kecil untuk HP lama.
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (canSignRelease) signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Gunakan debug keystore bawaan Android Gradle Plugin.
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
  // Source Kotlin proyek ini berada di app/src/main/com/tenpos/lite/...,
  // app/src/test/com/tenpos/lite/..., dan app/src/androidTest/com/tenpos/lite/...
  // (bukan folder java/ atau kotlin/ bawaan AGP).
  // Tanpa pendaftaran eksplisit ini AGP build hijau tetapi tidak mengompilasi
  // kelas aplikasi ke DEX, sehingga MainActivity ClassNotFoundException saat dibuka.
  // Root srcDir dipersempit ke folder paket final agar hanya source
  // com.tenpos.lite yang dikompilasi.
  // AGP 9 built-in Kotlin hanya mengompilasi folder yang didaftarkan ke set
  // "kotlin" (bukan "java"), jadi root paket didaftarkan ke kotlin.directories.
  sourceSets {
    getByName("main") { kotlin.directories += "src/main/com/tenpos/lite" }
    getByName("test") { kotlin.directories += "src/test/com/tenpos/lite" }
    getByName("androidTest") { kotlin.directories += "src/androidTest/com/tenpos/lite" }
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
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
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.mlkit.text.recognition)

  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  "ksp"(libs.androidx.room.compiler)
}



// Nama berkas APK selalu persis tenposlite.apk, baik build uji internal
// maupun signed release. Nama artifact GitHub Actions diatur workflow.
androidComponents {
  onVariants { variant ->
    val variantName = variant.name.replaceFirstChar { it.uppercase() }
    val copyApk = tasks.register<Copy>("copyTenPosLiteApk$variantName") {
      from(variant.artifacts.get(SingleArtifact.APK)) {
        include("*.apk")
        rename { "tenposlite.apk" }
      }
      into(layout.buildDirectory.dir("outputs/apk/${variant.buildType}"))
    }
    tasks.configureEach {
      if (name == "assemble$variantName") {
        dependsOn(copyApk)
      }
    }
  }
}
