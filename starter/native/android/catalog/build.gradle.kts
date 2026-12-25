plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.plugin.compose")
}

android {
  namespace = "dev.example.contextstarter.catalog"
  compileSdk = libs.versions.sdk.get().toInt()
  defaultConfig {
    applicationId = "dev.example.contextstarter.catalog"
    minSdk = libs.versions.minimum.get().toInt()
    targetSdk = libs.versions.sdk.get().toInt()
    versionCode = 1
    versionName = "0.1.0"
  }
  buildFeatures { compose = true }
}

dependencies {
  implementation(project(":ui"))
  implementation(platform(libs.compose))
  implementation(libs.activity)
  implementation(libs.material)
}
