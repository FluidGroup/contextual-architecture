plugins {
  id("com.android.library")
  id("org.jetbrains.kotlin.plugin.compose")
}

android {
  namespace = "dev.example.contextstarter.ui"
  compileSdk = libs.versions.sdk.get().toInt()
  defaultConfig { minSdk = libs.versions.minimum.get().toInt() }
  buildFeatures { compose = true }
}

dependencies {
  implementation(platform(libs.compose))
  implementation(libs.material)
  implementation(libs.icons)
  implementation(libs.preview)
  debugImplementation(libs.tooling)
}
