import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

fun resolveApiBaseUrl(): String {
  val envVar = System.getenv("API_BASE_URL")?.trim().orEmpty()
  if (envVar.isNotEmpty()) return envVar
  val envFile = rootProject.file(".env")
  if (envFile.exists()) {
    val props = Properties()
    envFile.inputStream().use { props.load(it) }
    return props.getProperty("API_BASE_URL", "").trim()
  }
  return ""
}

android {
  namespace = "com.aistudio.wasel.customer"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.wasel.customer"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"

    val escapedApiUrl = resolveApiBaseUrl().replace("\\", "\\\\").replace("\"", "\\\"")
    buildConfigField("String", "API_BASE_URL", "\"$escapedApiUrl\"")
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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
}

dependencies {
  implementation(project(":core"))
  implementation(libs.play.services.location)
}
