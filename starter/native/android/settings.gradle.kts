pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
  plugins {
    id("com.android.application") version "9.4.0"
    id("com.android.library") version "9.4.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    exclusiveContent {
      forRepository {
        ivy {
          url = uri("https://codeload.github.com/FluidGroup/kotlin-containerization/zip/")
          patternLayout { artifact("[revision]") }
          metadataSources { artifact() }
        }
      }
      filter { includeModule("io.vergegroup", "containerization") }
    }
  }
}

rootProject.name = "ContextStarter"
include(":app", ":catalog", ":service", ":ui", ":containerization")
