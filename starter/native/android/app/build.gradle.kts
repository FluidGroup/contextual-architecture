plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.plugin.compose")
}

android {
  namespace = "dev.example.contextstarter"
  compileSdk = libs.versions.sdk.get().toInt()
  defaultConfig {
    applicationId = "dev.example.contextstarter"
    minSdk = libs.versions.minimum.get().toInt()
    targetSdk = libs.versions.sdk.get().toInt()
    versionCode = 1
    versionName = "0.1.0"
  }
  buildFeatures { compose = true }
  testOptions.unitTests {
    isIncludeAndroidResources = true
    all { it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2") }
  }
}

dependencies {
  implementation(project(":service"))
  implementation(project(":ui"))
  implementation(platform(libs.compose))
  implementation(libs.activity)
  implementation(libs.material)
  implementation(libs.icons)
  implementation(libs.lifecycle.compose)
  implementation(libs.viewmodel)
  implementation(libs.navigation)
  testImplementation(libs.junit)
  testImplementation(libs.coroutinesTest)
  testImplementation(libs.robolectric)
}
