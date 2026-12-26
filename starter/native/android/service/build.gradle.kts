plugins {
  id("com.android.library")
}

android {
  namespace = "dev.example.contextstarter.service"
  compileSdk = libs.versions.sdk.get().toInt()
  defaultConfig { minSdk = libs.versions.minimum.get().toInt() }
}

dependencies {
  implementation(project(":containerization"))
  api(libs.coroutines)
}
