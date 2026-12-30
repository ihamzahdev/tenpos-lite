plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.ihamzah.tenposlite"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.ihamzah.tenposlite"
    minSdk = 26 // Android 8.0, target HP lama RAM 2 GB
    targetSdk = 35 // Lebih konservatif untuk Android 8-14; compileSdk tetap 37 untuk library
    versionCode = 5
    versionName = "1.1.3"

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
  // Source Kotlin proyek ini berada di app/src/main/com/..., app/src/test/com/...,
  // dan app/src/androidTest/com/... (bukan folder java/ atau kotlin/ bawaan AGP).
  // Tanpa pendaftaran eksplisit ini AGP build hijau tetapi tidak mengompilasi
  // kelas aplikasi ke DEX, sehingga MainActivity ClassNotFoundException saat dibuka.
  // Root srcDir adalah folder induk paket "com" agar package tetap cocok.
  // AGP 9 built-in Kotlin hanya mengompilasi folder yang didaftarkan ke set
  // "kotlin" (bukan "java"), jadi root paket didaftarkan ke kotlin.directories.
  sourceSets {
    getByName("main") { kotlin.directories += "src/main" }
    getByName("test") { kotlin.directories += "src/test" }
    getByName("androidTest") { kotlin.directories += "src/androidTest" }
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

// Diagnostik sementara: tampilkan penyebab gagal build sebagai annotation CI
// karena log job tidak bisa dibaca dari luar. Hapus setelah CI hijau.
gradle.buildFinished {
  val failure = failure
  if (failure != null) {
    val detail = generateSequence(failure as Throwable?) { it.cause }
      .joinToString("\n--- cause ---\n") { it.toString() }
    val failureRegex = Regex("<testcase name=\"([^\"]+)\" classname=\"([^\"]+)\"[\\s\\S]*?<failure message=\"([^\"]+)\"")
    val testReports = fileTree("build/test-results") { include("**/*.xml") }
      .files.sorted().flatMap { file ->
        failureRegex.findAll(file.readText()).map { m ->
          m.groupValues[2] + "." + m.groupValues[1] + " :: " + m.groupValues[3]
        }.toList()
      }.joinToString("\n")
    val combined = detail + "\n=== TEST XML ===\n" + testReports
    println("::error title=Gradle failure::" + combined.replace("\n", "%0A").take(30000))
  }
}
