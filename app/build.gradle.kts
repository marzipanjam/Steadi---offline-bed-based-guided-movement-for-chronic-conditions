import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

abstract class FetchPiperModelsTask : DefaultTask() {
  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @get:Input
  abstract val staticAssetsDirPath: org.gradle.api.provider.Property<String>

  @TaskAction
  fun download() {
    val root = outputDir.get().asFile
    val staticRoot = File(staticAssetsDirPath.get())
    val models = listOf(
      Triple(
        "piper/en_GB-alba-medium/en_GB-alba-medium.onnx",
        "https://huggingface.co/csukuangfj/vits-piper-en_GB-alba-medium/resolve/main/en_GB-alba-medium.onnx",
        "c904d007a8047ab13628b021351b983d0a2627c0d7a81c64a6fe9ad661adb1cf"
      ),
      Triple(
        "piper/en_GB-vctk-medium/en_GB-vctk-medium.onnx",
        "https://huggingface.co/csukuangfj/vits-piper-en_GB-vctk-medium/resolve/main/en_GB-vctk-medium.onnx",
        "589b35f4acb05410179f0e46f34c2749634dde801b1e2883717782b100b6e9d5"
      )
    )
    // Remove any stale Alan model from previous builds
    File(root, "piper/en_GB-alan-medium").takeIf { it.exists() }?.deleteRecursively()

    for ((relPath, url, expectedSha256) in models) {
      val staticFile = File(staticRoot, relPath)
      val target = File(root, relPath)
      // If committed directly inside src/main/assets/, skip download to avoid duplicate assets
      if (staticFile.exists() && sha256Of(staticFile) == expectedSha256) {
        if (target.exists()) target.delete()
        continue
      }
      if (target.exists() && sha256Of(target) == expectedSha256) continue
      target.parentFile?.mkdirs()
      val tmp = File(target.parentFile, "${target.name}.part")
      var lastError: Throwable? = null
      var downloaded = false
      for (attempt in 1..3) {
        try {
          if (tmp.exists()) tmp.delete()
          var currentUrl = url
          var conn: HttpURLConnection
          var redirects = 0
          while (true) {
            conn = URI.create(currentUrl).toURL().openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("User-Agent", "SteadiPace-Android-Build/1.0")
            conn.connectTimeout = 30_000
            conn.readTimeout = 180_000
            val code = conn.responseCode
            if (code in 301..308 && redirects < 6) {
              val loc = conn.getHeaderField("Location") ?: error("Redirect missing Location for $currentUrl")
              conn.disconnect()
              currentUrl = if (loc.startsWith("http")) loc else URI.create(currentUrl).resolve(loc).toString()
              redirects++
              continue
            }
            if (code !in 200..299) {
              conn.disconnect()
              error("Failed to download $url (HTTP $code)")
            }
            break
          }
          try {
            conn.inputStream.use { input ->
              tmp.outputStream().use { out -> input.copyTo(out) }
            }
          } finally {
            conn.disconnect()
          }
          val actualSha256 = sha256Of(tmp)
          if (actualSha256 != expectedSha256) {
            tmp.delete()
            error("SHA-256 mismatch for $relPath: expected $expectedSha256, got $actualSha256")
          }
          if (target.exists()) target.delete()
          if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
          }
          downloaded = true
          break
        } catch (err: Throwable) {
          lastError = err
          tmp.delete()
          if (attempt < 3) {
            Thread.sleep(attempt * 2_000L)
          }
        }
      }
      if (!downloaded) {
        error("Failed to fetch $relPath after 3 attempts: ${lastError?.message}")
      }
    }
  }

  private fun sha256Of(file: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
      val buf = ByteArray(64 * 1024)
      while (true) {
        val read = input.read(buf)
        if (read <= 0) break
        md.update(buf, 0, read)
      }
    }
    return md.digest().joinToString("") { "%02x".format(it) }
  }
}

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "app.steadipace.android"
    minSdk = 24
    targetSdk = 37
    versionCode = 2
    versionName = "1.1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    ndk {
      abiFilters += listOf("arm64-v8a", "x86_64")
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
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
      isCrunchPngs = false
      isMinifyEnabled = false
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
  androidResources {
    noCompress += listOf("onnx")
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
}

val fetchPiperModelsTask = tasks.register<FetchPiperModelsTask>("fetchPiperModels") {
  outputDir.set(layout.buildDirectory.dir("generated/piperAssets"))
  staticAssetsDirPath.set(layout.projectDirectory.dir("src/main/assets").asFile.absolutePath)
}

androidComponents {
  onVariants { variant ->
    variant.sources.assets?.addGeneratedSourceDirectory(
      fetchPiperModelsTask,
      FetchPiperModelsTask::outputDir
    )
  }
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation("com.github.k2-fsa:sherpa-onnx:v1.12.23")
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.moshi.kotlin)
  implementation(libs.zxing.core)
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
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
