plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.aistudio.wasel.core"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    minSdk = 24
    consumerProguardFiles("consumer-rules.pro")
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
  }
}

dependencies {
  api(platform(libs.androidx.compose.bom))
  api(libs.androidx.activity.compose)
  api(libs.androidx.compose.material.icons.core)
  api(libs.androidx.compose.material.icons.extended)
  api(libs.androidx.compose.material3)
  api(libs.androidx.compose.ui)
  api(libs.androidx.compose.ui.graphics)
  api(libs.androidx.compose.ui.tooling.preview)
  api(libs.androidx.core.ktx)
  api(libs.androidx.datastore.preferences)
  api(libs.androidx.lifecycle.runtime.compose)
  api(libs.androidx.lifecycle.runtime.ktx)
  api(libs.androidx.lifecycle.viewmodel.compose)
  api(libs.coil.compose)
  api(libs.converter.moshi)
  api(libs.kotlinx.coroutines.android)
  api(libs.kotlinx.coroutines.core)
  api(libs.moshi.kotlin)
  api(libs.okhttp)
  api(libs.retrofit)
  api(platform(libs.firebase.bom))
  api(libs.firebase.auth)
  api(libs.firebase.firestore)
  api(libs.androidx.credentials)
  api(libs.androidx.credentials.play.services)
  api(libs.googleid)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}
