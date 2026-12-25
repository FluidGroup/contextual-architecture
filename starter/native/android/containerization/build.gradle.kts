import java.security.MessageDigest

plugins { id("com.android.library") }

// Use the app's Android Gradle plugin to build kotlin-containerization 0.1.0.
val upstream = configurations.create("upstream")
val revision = "d9abdfd1b8fb1348d8d39d25c1b95d6dcc619a96"

abstract class ExtractKotlin : DefaultTask() {
  @get:InputFile abstract val sourceZip: RegularFileProperty
  @get:OutputDirectory abstract val destination: DirectoryProperty
  @get:Inject abstract val archives: ArchiveOperations
  @get:Inject abstract val files: FileSystemOperations

  @TaskAction
  fun extract() {
    val source = sourceZip.asFile.get()
    val hash = MessageDigest.getInstance("SHA-256").digest(source.readBytes()).joinToString("") { "%02x".format(it) }
    check(hash == "439da66510048b1e3075db7de7b3348f7faa48762f4bc07c860fde46f207adbe") {
      "Unexpected kotlin-containerization archive: $hash"
    }
    files.sync {
      from(archives.zipTree(source))
      include("*/containerization/src/main/kotlin/**/*.kt")
      into(destination)
    }
  }
}

android {
  namespace = "io.vergegroup.containerization"
  compileSdk = libs.versions.sdk.get().toInt()
  defaultConfig { minSdk = libs.versions.minimum.get().toInt() }
}

androidComponents.onVariants { variant ->
  val extract = tasks.register<ExtractKotlin>("extractKotlinFor" + variant.name.replaceFirstChar { it.uppercase() }) {
    sourceZip.set(layout.file(upstream.elements.map { it.single().asFile }))
  }
  variant.sources.kotlin?.addGeneratedSourceDirectory(extract, ExtractKotlin::destination)
}

dependencies {
  add(upstream.name, "io.vergegroup:containerization:$revision@zip")
  api(libs.coroutines)
}
